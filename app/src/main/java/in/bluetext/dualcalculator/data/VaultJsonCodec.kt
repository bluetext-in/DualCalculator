package `in`.bluetext.dualcalculator.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal object VaultJsonCodec {
    fun decode(raw: String): VaultData = try {
        val root = JSONObject(raw)
        val data = VaultData()
        root.optJSONArray("notes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                data.notes.add(VaultNote(o.optString("id", UUID.randomUUID().toString()), o.optString("title", ""), o.optString("body", ""), o.optLong("updatedAt", System.currentTimeMillis())))
            }
        }
        root.optJSONArray("passwords")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                data.passwords.add(VaultPassword(o.optString("id", UUID.randomUUID().toString()), o.optString("title", ""), o.optString("username", ""), o.optString("password", ""), o.optString("note", "")))
            }
        }
        root.optJSONArray("contacts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                data.contacts.add(VaultContact(o.optString("id", UUID.randomUUID().toString()), o.optString("name", ""), o.optString("phone", ""), o.optString("email", ""), o.optString("note", "")))
            }
        }
        root.optJSONArray("messages")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                data.messages.add(VaultMessage(o.optString("id", UUID.randomUUID().toString()), o.optString("sender", ""), o.optString("body", ""), o.optLong("timestamp", System.currentTimeMillis())))
            }
        }
        root.optJSONArray("files")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                data.files.add(VaultFile(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    displayName = o.optString("displayName", "file"),
                    mimeType = o.optString("mimeType", "application/octet-stream"),
                    sizeBytes = o.optLong("sizeBytes", 0L),
                    storedFileName = o.optString("storedFileName", ""),
                    addedAt = o.optLong("addedAt", System.currentTimeMillis()),
                    folderId = o.optString("folderId", "").ifBlank { null },
                    trashedAt = if (o.has("trashedAt") && !o.isNull("trashedAt")) o.optLong("trashedAt") else null,
                    isEncrypted = o.optBoolean("isEncrypted", false)
                ))
            }
        }
        root.optJSONArray("folders")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                data.folders.add(VaultFolder(o.optString("id", UUID.randomUUID().toString()), o.optString("name", "Folder"), o.optLong("createdAt", System.currentTimeMillis())))
            }
        }
        data
    } catch (_: Exception) {
        VaultData()
    }

    fun encode(data: VaultData): String {
        val root = JSONObject()
        root.put("notes", JSONArray().apply { data.notes.forEach { n -> put(JSONObject().apply { put("id", n.id); put("title", n.title); put("body", n.body); put("updatedAt", n.updatedAt) }) } })
        root.put("passwords", JSONArray().apply { data.passwords.forEach { p -> put(JSONObject().apply { put("id", p.id); put("title", p.title); put("username", p.username); put("password", p.password); put("note", p.note) }) } })
        root.put("contacts", JSONArray().apply { data.contacts.forEach { c -> put(JSONObject().apply { put("id", c.id); put("name", c.name); put("phone", c.phone); put("email", c.email); put("note", c.note) }) } })
        root.put("messages", JSONArray().apply { data.messages.forEach { m -> put(JSONObject().apply { put("id", m.id); put("sender", m.sender); put("body", m.body); put("timestamp", m.timestamp) }) } })
        root.put("files", JSONArray().apply {
            data.files.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id); put("displayName", f.displayName); put("mimeType", f.mimeType); put("sizeBytes", f.sizeBytes)
                    put("storedFileName", f.storedFileName); put("addedAt", f.addedAt)
                    put("folderId", f.folderId ?: JSONObject.NULL); put("trashedAt", f.trashedAt ?: JSONObject.NULL); put("isEncrypted", f.isEncrypted)
                })
            }
        })
        root.put("folders", JSONArray().apply { data.folders.forEach { fld -> put(JSONObject().apply { put("id", fld.id); put("name", fld.name); put("createdAt", fld.createdAt) }) } })
        return root.toString()
    }
}
