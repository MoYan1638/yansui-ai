package com.mobileagent.app

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.mobileagent.core.writeTextCompat
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * 数据备份/恢复：把用户数据打成 zip 导出，或从 zip 恢复。
 *
 * 跨设备可用的关键：API Key 用 Android Keystore 加密，密文换机后解不开。
 * 所以导出时把 Key 解密成明文随包走，恢复时用本机 Keystore 重新加密落盘。
 * → 备份文件含明文 Key，UI 必须提示用户妥善保管、不要外传。
 *
 * 密码加密（V3）：导出时可设密码，整个 zip 用 AES-256-GCM 加密包进一个 JSON 信封
 * （PBKDF2WithHmacSHA256 派生密钥）。加密后文件不再含任何明文，Key 也不怕外泄。
 * 不设密码保持旧的明文 zip 格式，旧备份照常能导入。
 */
object BackupManager {

    private const val MANIFEST = "manifest.json"
    private const val FORMAT = "yansui-backup"
    private const val VERSION = 1
    private const val ENC_FORMAT = "yansui-backup-enc"

    /** PBKDF2 迭代次数：OWASP 2023 建议 60 万，移动端取 21 万平衡首次导出耗时（<1s）与暴力破解成本 */
    private const val PBKDF2_ITERATIONS = 210_000

    data class Result(
        val ok: Boolean,
        val message: String,
        val count: Int = 0,
        /** 备份已加密但没给密码：UI 应弹密码框后带密码重试 */
        val needsPassword: Boolean = false
    )

    /** 需要进备份的文件（相对 filesDir）。技能正文不备份——它随 APK 分发 + GitHub 热更新 */
    private fun dataFiles(root: Path): List<Path> {
        val out = mutableListOf<Path>()
        listOf("config.json", "keys.json").forEach {
            val p = root.resolve(it)
            if (Files.exists(p)) out.add(p)
        }
        val dataDir = root.resolve("data")
        if (Files.exists(dataDir)) {
            Files.walk(dataDir).use { s ->
                s.filter { Files.isRegularFile(it) && !it.fileName.toString().endsWith(".tmp") }
                    .forEach { out.add(it) }
            }
        }
        // 技能的用户设置（合规确认等勾选状态）；只备 settings.json，正文不备
        val skillsDir = root.resolve("skills")
        if (Files.exists(skillsDir)) {
            Files.walk(skillsDir).use { s ->
                s.filter { Files.isRegularFile(it) && it.fileName.toString() == "settings.json" }
                    .forEach { out.add(it) }
            }
        }
        return out
    }

    /** 导出到用户通过系统文件选择器（SAF）选定的 uri；password 非空时整包加密 */
    fun export(ctx: Context, root: Path, uri: Uri, password: String? = null): Result = runCatching {
        val files = dataFiles(root)
        val names = mutableListOf<String>()
        val zipBytes = ByteArrayOutputStream().use { baos ->
            ZipOutputStream(baos.buffered()).use { zip ->
                files.forEach { f ->
                    val rel = root.relativize(f).toString().replace('\\', '/')
                    val text = String(Files.readAllBytes(f), Charsets.UTF_8)
                    // 明文 Key 随包走，换机/重装后恢复才能继续用
                    val plain = when (rel) {
                        "config.json" -> transformKey(text, decrypt = true)
                        "keys.json" -> transformKeys(text, decrypt = true)
                        else -> text
                    }
                    zip.putNextEntry(ZipEntry(rel))
                    zip.write(plain.toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                    names.add(rel)
                }
                val manifest = buildJsonObject {
                    put("format", JsonPrimitive(FORMAT))
                    put("version", JsonPrimitive(VERSION))
                    put("time", JsonPrimitive(System.currentTimeMillis()))
                    put("files", JsonArray(names.map { JsonPrimitive(it) }))
                }.toString()
                zip.putNextEntry(ZipEntry(MANIFEST))
                zip.write(manifest.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            baos.toByteArray()
        }
        val os = ctx.contentResolver.openOutputStream(uri)
            ?: return Result(false, "无法写入所选文件")
        os.use { out ->
            val payload = if (password.isNullOrBlank()) zipBytes
                          else encryptBytes(zipBytes, password).toByteArray(Charsets.UTF_8)
            out.write(payload)
        }
        val suffix = if (password.isNullOrBlank()) "" else "（已加密）"
        Result(true, "已导出 ${files.size} 项数据$suffix", files.size)
    }.getOrDefault(Result(false, "导出失败，请重试"))

    /** 从 zip 恢复；覆盖式，调用方须先二次确认。加密备份需带正确密码 */
    fun import(ctx: Context, root: Path, uri: Uri, password: String? = null): Result = runCatching {
        val raw = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return Result(false, "无法读取所选文件")
        val head = String(raw, 0, minOf(raw.size, 64), Charsets.UTF_8)
        val zipBytes: ByteArray
        if (head.contains("\"$ENC_FORMAT\"")) {
            if (password.isNullOrBlank()) return Result(false, "该备份已加密，需要导出时设置的密码", needsPassword = true)
            zipBytes = decryptBytes(raw.toString(Charsets.UTF_8), password)
                ?: return Result(false, "密码错误或备份文件已损坏")
        } else {
            zipBytes = raw
        }
        val entries = mutableMapOf<String, String>()
        java.io.ByteArrayInputStream(zipBytes).use { input ->
            ZipInputStream(input.buffered()).use { zip ->
                var e: ZipEntry?
                while (zip.nextEntry.also { e = it } != null) {
                    val entry = e ?: continue
                    if (entry.isDirectory) continue
                    // 防 Zip Slip：归一化后不得越界到上层或绝对路径
                    val name = java.nio.file.Paths.get(entry.name).normalize().toString().replace('\\', '/')
                    if (name.startsWith("..") || name.startsWith("/")) continue
                    entries[name] = String(zip.readBytes(), Charsets.UTF_8)
                    zip.closeEntry()
                }
            }
        }
        val manifestText = entries[MANIFEST] ?: return Result(false, "不是言岁AI的备份文件")
        val manifest = runCatching { Json.parseToJsonElement(manifestText).jsonObject }.getOrNull()
            ?: return Result(false, "备份清单已损坏")
        if (manifest["format"]?.jsonPrimitive?.contentOrNull != FORMAT)
            return Result(false, "不是言岁AI的备份文件")
        val version = manifest["version"]?.jsonPrimitive?.intOrNull ?: 0
        if (version > VERSION) return Result(false, "备份来自更新版本，请先升级应用")

        var n = 0
        entries.forEach { (name, text) ->
            if (name == MANIFEST) return@forEach
            val out = when (name) {
                "config.json" -> transformKey(text, decrypt = false)
                "keys.json" -> transformKeys(text, decrypt = false)
                else -> text
            }
            val p = root.resolve(name)
            p.parent?.let { Files.createDirectories(it) }
            p.writeTextCompat(out) // 原子写：进程被杀不留半截文件
            n++
        }
        Result(true, "已恢复 $n 项数据", n)
    }.getOrDefault(Result(false, "恢复失败，备份文件可能损坏"))

    // ---------- 密码加密信封（AES-256-GCM + PBKDF2） ----------

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec)
        return SecretKeySpec(key.encoded, "AES")
    }

    /** zip 字节 → 加密信封 JSON 字符串 */
    private fun encryptBytes(plain: ByteArray, password: String): String {
        val rnd = SecureRandom()
        val salt = ByteArray(16).also(rnd::nextBytes)
        val iv = ByteArray(12).also(rnd::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
        val data = cipher.doFinal(plain)
        return buildJsonObject {
            put("format", JsonPrimitive(ENC_FORMAT))
            put("kdf", JsonPrimitive("PBKDF2WithHmacSHA256"))
            put("iterations", JsonPrimitive(PBKDF2_ITERATIONS))
            put("salt", JsonPrimitive(Base64.encodeToString(salt, Base64.NO_WRAP)))
            put("iv", JsonPrimitive(Base64.encodeToString(iv, Base64.NO_WRAP)))
            put("data", JsonPrimitive(Base64.encodeToString(data, Base64.NO_WRAP)))
        }.toString()
    }

    /** 信封 JSON → zip 字节；密码错误（GCM 校验失败）或结构损坏返回 null */
    private fun decryptBytes(envelope: String, password: String): ByteArray? = runCatching {
        val o = Json.parseToJsonElement(envelope).jsonObject
        if (o["format"]?.jsonPrimitive?.contentOrNull != ENC_FORMAT) return null
        val salt = Base64.decode(o["salt"]!!.jsonPrimitive.content, Base64.NO_WRAP)
        val iv = Base64.decode(o["iv"]!!.jsonPrimitive.content, Base64.NO_WRAP)
        val data = Base64.decode(o["data"]!!.jsonPrimitive.content, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
        cipher.doFinal(data)
    }.getOrNull()

    /** 单 Key 字段加/解密 */
    private fun transformKey(text: String, decrypt: Boolean): String = runCatching {
        val o = Json.parseToJsonElement(text).jsonObject
        val cur = o["apiKey"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val next = if (decrypt) (ApiKeyVault.decrypt(cur) ?: cur)
                   else (ApiKeyVault.encrypt(cur) ?: cur)
        JsonObject(o.toMutableMap().apply { put("apiKey", JsonPrimitive(next)) }).toString()
    }.getOrDefault(text)

    /** keys.json 全量 value 加/解密 */
    private fun transformKeys(text: String, decrypt: Boolean): String = runCatching {
        val o = Json.parseToJsonElement(text).jsonObject
        val mapped = JsonObject(o.mapValues { (_, v) ->
            val cur = v.jsonPrimitive.contentOrNull.orEmpty()
            val next = if (decrypt) (ApiKeyVault.decrypt(cur) ?: cur)
                       else (ApiKeyVault.encrypt(cur) ?: cur)
            JsonPrimitive(next)
        })
        mapped.toString()
    }.getOrDefault(text)
}
