package nukinderuru

interface KeyValueStorage {
    fun set(key: String, value: StudentRecord, ttlSeconds: Long? = null): Boolean

    fun get(key: String): StudentRecord?

    fun exists(key: String): Boolean

    fun delete(key: String): Boolean

    fun update(key: String, patch: StudentRecordPatch): Boolean

    fun keys(): List<String>

    fun rename(oldKey: String, newKey: String): Boolean

    fun ttl(key: String): Long?

    fun find(pattern: StudentRecordPatch): List<String>

    fun showAll(): List<Pair<String, StudentRecord>>

    fun upload(path: String): Int

    fun export(path: String): Int
}