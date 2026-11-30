"""言岁AI 内置 Python 执行器（Chaquopy 源集模块）。

由 Kotlin 侧 PythonRunner 调用：
- run_script(script, workdir, args) —— 以 __main__ 身份执行技能里的 .py 脚本
- run_code(code, workdir, args)    —— 内联执行一段 Python 代码

两者都返回 JSON 字符串：{"code": 退出码, "stdout": ..., "stderr": ...}
stdout/stderr 被捕获进结果（不落到 logcat），模型能直接看到脚本输出。
"""

import io
import json
import os
import runpy
import sys
import traceback
from contextlib import redirect_stdout, redirect_stderr


def _reset_env(workdir, script, args):
    """准备 chdir/argv/sys.path，返回恢复现场用的快照。"""
    snapshot = {"argv": sys.argv[:], "path": sys.path[:], "cwd": None}
    try:
        snapshot["cwd"] = os.getcwd()
    except OSError:
        snapshot["cwd"] = None  # 初始 cwd 可能不可读（Android 上常见），恢复时跳过
    if workdir:
        os.chdir(workdir)
    # 脚本所在目录加入 sys.path，支持脚本 import 同目录的自带模块/包
    base = os.path.dirname(os.path.abspath(script)) if script else os.getcwd()
    if base and base not in sys.path:
        sys.path.insert(0, base)
    sys.argv = ([script] if script else ["-c"]) + [str(a) for a in args]
    return snapshot


def _restore_env(snapshot):
    sys.argv = snapshot["argv"]
    sys.path = snapshot["path"]
    if snapshot["cwd"]:
        try:
            os.chdir(snapshot["cwd"])
        except OSError:
            pass


def _execute(runner, workdir, args):
    out, err = io.StringIO(), io.StringIO()
    code = 0
    snapshot = _reset_env(workdir, runner.__dict__.get("_script"), args)
    try:
        with redirect_stdout(out), redirect_stderr(err):
            try:
                runner()
            except SystemExit as e:
                # 脚本主动 sys.exit：None/0=成功，int=退出码，其余当 1
                if e.code is None:
                    code = 0
                elif isinstance(e.code, int):
                    code = e.code
                else:
                    code = 1
                    print(str(e.code), file=sys.stderr)
            except BaseException:
                code = 1
                traceback.print_exc(file=sys.stderr)
    finally:
        _restore_env(snapshot)
    return json.dumps(
        {"code": code, "stdout": out.getvalue(), "stderr": err.getvalue()},
        ensure_ascii=False,
    )


def run_script(script, workdir, args):
    def runner():
        runpy.run_path(script, run_name="__main__")

    runner.__dict__["_script"] = script
    return _execute(runner, workdir, args)


def run_code(code_src, workdir, args):
    compiled = compile(code_src, "<run_python>", "exec")

    def runner():
        exec(compiled, {"__name__": "__main__", "__file__": "<run_python>"})

    runner.__dict__["_script"] = None
    return _execute(runner, workdir, args)
