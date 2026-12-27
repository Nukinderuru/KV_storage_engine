package nukinderuru

import java.nio.file.Files
import java.nio.file.Path
import kotlin.math.max

/**
 * A self-balancing binary search tree that implements the `KeyValueStorage` interface.
 * This data structure ensures that the binary search tree remains balanced after insertions
 * and deletions, thereby maintaining logarithmic time complexity for common operations.
 *
 * This class provides the following functionalities:
 * - Insert a key-value pair with an optional time-to-live (TTL) for expiration.
 * - Retrieve the value associated with a key.
 * - Check the existence of a key.
 * - Delete a key-value pair.
 * - Update the value associated with a key using a patch object.
 * - List all existing keys in the tree.
 * - Rename a key while preserving its associated value.
 * - Query the remaining TTL for a given key.
 * - Find keys matching a specific pattern based on partial fields.
 * - Retrieve all key-value pairs in the tree.
 * - Load key-value pairs from a specified file into the tree.
 * - Export all key-value pairs to a file.
 *
 * Internally, it uses AVL tree balancing to ensure efficient performance across all
 * operations. Nodes are automatically balanced during insertions and deletions.
 * Expired entries (based on TTL) are purged during relevant operations, ensuring that
 * the tree holds only valid data.
 *
 * The class uses a private data structure, `Node`, to represent individual nodes in the tree.
 * Each node stores a key, a `StorageEntry` (which includes the value and expiration data), height,
 * and references to its left and right child nodes.
 *
 * Operations such as `insert`, `remove`, and `balance` are implemented to ensure that the
 * AVL tree maintains its balancing properties after each modification. Traversal methods
 * like `traverseInOrder` are used for searching, finding, and exporting keys and values.
 *
 * Expiration handling is supported by methods such as `purgeExpiredKey` and `purgeExpiredAll`,
 * which check and remove expired entries based on their TTL values.
 */
class SelfBalancingBinarySearchTree : KeyValueStorage {
    private data class Node(
        var key: String,
        var entry: StorageEntry,
        var height: Int = 1,
        var left: Node? = null,
        var right: Node? = null
    )

    private var root: Node? = null

    /**
     * Inserts or updates a record in the storage associated with a given key,
     * optionally assigning a time-to-live (TTL) for the record.
     *
     * @param key The key to associate with the record.
     * @param value The record to store, represented as a [StudentRecord].
     * @param ttlSeconds The time-to-live for the record in seconds. If `null`,
     * the record is stored without an expiration time.
     * @return `true` if the operation was successful.
     */
    override fun set(key: String, value: StudentRecord, ttlSeconds: Long?): Boolean {
        val expiresAtMillis = ttlSeconds?.let { System.currentTimeMillis() + it * MILLIS_IN_SECOND }
        root = insert(root, key, StorageEntry(value, expiresAtMillis))
        return true
    }

    /**
     * Retrieves the [StudentRecord] associated with the given key.
     * If the key is expired or does not exist, returns `null`.
     *
     * @param key The key whose associated [StudentRecord] is to be retrieved.
     * @return The [StudentRecord] associated with the key, or `null` if the key does not exist
     *         or the associated record has expired.
     */
    override fun get(key: String): StudentRecord? {
        if (purgeExpiredKey(key)) return null
        return search(root, key)?.entry?.value
    }

    /**
     * Checks whether a record associated with the given key exists in the storage.
     * A key is considered to exist if it is present in the storage and has not expired.
     *
     * @param key The key to check the existence of in the storage.
     * @return `true` if the key exists and is not expired; otherwise, `false`.
     */
    override fun exists(key: String): Boolean {
        if (purgeExpiredKey(key)) return false
        return search(root, key) != null
    }

    /**
     * Deletes the key-value pair associated with the specified key from the storage.
     * If the specified key is expired or does not exist, the operation has no effect.
     *
     * @param key The key identifying the record to be deleted.
     * @return `true` if the key was successfully deleted; `false` if the key does not exist
     *         or is already expired.
     */
    override fun delete(key: String): Boolean {
        if (purgeExpiredKey(key)) return false
        if (search(root, key) == null) return false
        root = remove(root, key)
        return true
    }

    /**
     * Updates specific fields of the student record associated with the provided key.
     * If the key is expired or does not exist, the update will not be performed.
     *
     * @param key The key identifying the record to be updated.
     * @param patch An instance of [StudentRecordPatch] describing the fields to be updated.
     *              Fields set to `null` will remain unchanged.
     * @return `true` if the record was successfully updated, or `false` if the key
     *         does not exist or is expired.
     */
    override fun update(key: String, patch: StudentRecordPatch): Boolean {
        if (purgeExpiredKey(key)) return false
        val node = search(root, key) ?: return false
        val current = node.entry.value
        node.entry = node.entry.copy(
            value = StudentRecord(
                lastName = patch.lastName ?: current.lastName,
                firstName = patch.firstName ?: current.firstName,
                birthYear = patch.birthYear ?: current.birthYear,
                city = patch.city ?: current.city,
                coins = patch.coins ?: current.coins
            )
        )
        return true
    }

    /**
     * Retrieves a sorted list of all keys currently stored in the self-balancing binary search tree.
     * Expired keys are removed from the storage before returning the list.
     *
     * @return A list of keys sorted in ascending order. Expired keys are excluded.
     */
    override fun keys(): List<String> {
        purgeExpiredAll()
        val keys = mutableListOf<String>()
        traverseInOrder(root) { keys.add(it.key) }
        return keys
    }

    /**
     * Renames a key in the self-balancing binary search tree.
     * If the old key exists and is not expired, it is removed from the tree,
     * and a new key with the same value is inserted in its place.
     *
     * @param oldKey The existing key to be renamed.
     * @param newKey The new key to replace the old key.
     * @return `true` if the renaming operation was successful (i.e., the old key existed
     *         and was not expired); otherwise, `false`.
     */
    override fun rename(oldKey: String, newKey: String): Boolean {
        if (purgeExpiredKey(oldKey)) return false
        val node = search(root, oldKey) ?: return false
        val entry = node.entry
        root = remove(root, oldKey)
        root = insert(root, newKey, entry)
        return true
    }

    /**
     * Retrieves the time-to-live (TTL) in seconds for the specified key if it exists
     * and is not expired. If the key does not exist or is expired, returns `null`.
     *
     * @param key The key whose TTL is to be retrieved.
     * @return The remaining time-to-live in seconds, or `null` if the key does not
     * exist or is expired.
     */
    override fun ttl(key: String): Long? {
        if (purgeExpiredKey(key)) return null
        val expiresAtMillis = search(root, key)?.entry?.expiresAtMillis ?: return null
        val remainingMillis = expiresAtMillis - System.currentTimeMillis()
        if (remainingMillis <= 0) {
            root = remove(root, key)
            return null
        }
        return (remainingMillis + MILLIS_IN_SECOND - 1) / MILLIS_IN_SECOND
    }

    /**
     * Finds and retrieves a list of keys associated with records that match the specified pattern.
     *
     * @param pattern An instance of [StudentRecordPatch] specifying the fields to match.
     *                Fields in the pattern set to `null` are treated as wildcards and will not
     *                be considered during the matching process.
     * @return A list of keys whose associated records match the given pattern.
     *         If no matching records are found, returns an empty list.
     */
    override fun find(pattern: StudentRecordPatch): List<String> {
        purgeExpiredAll()
        val keys = mutableListOf<String>()
        traverseInOrder(root) { node ->
            if (matches(node.entry.value, pattern)) {
                keys.add(node.key)
            }
        }
        return keys
    }

    /**
     * Retrieves all key-value pairs stored in the self-balancing binary search tree.
     * Expired keys are purged from the tree before retrieval.
     *
     * @return A list of pairs, where each pair contains a key as a string and the associated
     * [StudentRecord]. The list is sorted in ascending order of keys.
     */
    override fun showAll(): List<Pair<String, StudentRecord>> {
        purgeExpiredAll()
        val records = mutableListOf<Pair<String, StudentRecord>>()
        traverseInOrder(root) { records.add(it.key to it.entry.value) }
        return records
    }

    /**
     * Uploads data into the storage from the specified file path. The file is expected to
     * contain records in a predefined format, where each line represents a key-value pair.
     * For each valid line, the corresponding key-value pair is parsed and added to the storage.
     *
     * @param path The file path to load data from. Each line of the file should represent
     *             a key-value pair in the appropriate format.
     * @return The total number of records successfully loaded into storage.
     */
    override fun upload(path: String): Int {
        var loaded = 0
        Files.readAllLines(Path.of(path)).forEach { line ->
            parseStorageLine(line)?.let { (key, record) ->
                set(key, record)
                loaded++
            }
        }
        return loaded
    }

    /**
     * Exports all key-value pairs stored in the self-balancing binary search tree
     * to a specified file. The data is written in a predefined format, where each line
     * represents a key-value pair.
     *
     * @param path The file path to save the exported data.
     *             Each line in the file will represent a key-value pair in the format:
     *             `<key> "<lastName>" "<firstName>" <birthYear> "<city>" <coins>`.
     * @return The total number of records successfully written to the file.
     */
    override fun export(path: String): Int {
        val records = showAll()
        Files.write(Path.of(path), records.map { (key, record) -> formatStorageLine(key, record) })
        return records.size
    }

    private fun insert(node: Node?, key: String, entry: StorageEntry): Node {
        node ?: return Node(key, entry)

        when {
            key < node.key -> node.left = insert(node.left, key, entry)
            key > node.key -> node.right = insert(node.right, key, entry)
            else -> {
                node.entry = entry
                return node
            }
        }

        return balance(node)
    }

    private fun balance(node: Node): Node {
        updateHeight(node)
        val factor = balanceFactor(node)

        if (factor > 1) {
            if (balanceFactor(node.left) < 0) {
                node.left = rotateLeft(node.left ?: return node)
            }
            return rotateRight(node)
        }

        if (factor < -1) {
            if (balanceFactor(node.right) > 0) {
                node.right = rotateRight(node.right ?: return node)
            }
            return rotateLeft(node)
        }

        return node
    }

    private fun updateHeight(node: Node) {
        node.height = max(height(node.left), height(node.right)) + 1
    }

    private fun height(node: Node?): Int = node?.height ?: 0

    private fun balanceFactor(node: Node?): Int = if (node == null) 0 else height(node.left) - height(node.right)

    private fun rotateLeft(node: Node): Node {
        val newRoot = node.right ?: return node
        val movedSubtree = newRoot.left

        newRoot.left = node
        node.right = movedSubtree

        updateHeight(node)
        updateHeight(newRoot)

        return newRoot
    }

    private fun rotateRight(node: Node): Node {
        val newRoot = node.left ?: return node
        val movedSubtree = newRoot.right

        newRoot.right = node
        node.left = movedSubtree

        updateHeight(node)
        updateHeight(newRoot)

        return newRoot
    }

    private fun purgeExpiredKey(key: String): Boolean {
        val node = search(root, key) ?: return false
        if (!isExpired(node.entry)) return false
        root = remove(root, key)
        return true
    }

    private fun search(node: Node?, key: String): Node? = when {
        node == null -> null
        key == node.key -> node
        key < node.key -> search(node.left, key)
        else -> search(node.right, key)
    }

    private fun isExpired(entry: StorageEntry): Boolean {
        val expiresAtMillis = entry.expiresAtMillis ?: return false
        return System.currentTimeMillis() >= expiresAtMillis
    }

    private fun remove(node: Node?, key: String): Node? {
        node ?: return null

        when {
            key < node.key -> node.left = remove(node.left, key)
            key > node.key -> node.right = remove(node.right, key)
            node.left == null -> return node.right
            node.right == null -> return node.left
            else -> {
                val successor = minNode(node.right ?: return node.left)
                node.key = successor.key
                node.entry = successor.entry
                node.right = remove(node.right, successor.key)
            }
        }

        return balance(node)
    }

    private fun minNode(node: Node): Node {
        var current = node
        while (current.left != null) {
            current = current.left ?: break
        }
        return current
    }

    private fun purgeExpiredAll() {
        val expiredKeys = mutableListOf<String>()
        traverseInOrder(root) { node ->
            if (isExpired(node.entry)) {
                expiredKeys.add(node.key)
            }
        }
        expiredKeys.forEach { root = remove(root, it) }
    }

    private fun traverseInOrder(node: Node?, action: (Node) -> Unit) {
        if (node == null) return
        traverseInOrder(node.left, action)
        action(node)
        traverseInOrder(node.right, action)
    }

    private fun matches(record: StudentRecord, pattern: StudentRecordPatch): Boolean =
        (pattern.lastName == null || pattern.lastName == record.lastName) &&
                (pattern.firstName == null || pattern.firstName == record.firstName) &&
                (pattern.birthYear == null || pattern.birthYear == record.birthYear) &&
                (pattern.city == null || pattern.city == record.city) &&
                (pattern.coins == null || pattern.coins == record.coins)

    private fun parseStorageLine(line: String): Pair<String, StudentRecord>? {
        val match = STORAGE_LINE_REGEX.matchEntire(line.trim()) ?: return null
        val key = match.groupValues[1]
        val lastName = match.groupValues[2]
        val firstName = match.groupValues[3]
        val birthYear = match.groupValues[4].toIntOrNull() ?: return null
        val city = match.groupValues[5]
        val coins = match.groupValues[6].toIntOrNull() ?: return null
        return key to StudentRecord(lastName, firstName, birthYear, city, coins)
    }

    private fun formatStorageLine(key: String, record: StudentRecord): String =
        "$key \"${record.lastName}\" \"${record.firstName}\" ${record.birthYear} \"${record.city}\" ${record.coins}"

    private companion object {
        const val MILLIS_IN_SECOND = 1_000L
        val STORAGE_LINE_REGEX = Regex("""(\S+)\s+"([^"]*)"\s+"([^"]*)"\s+(-?\d+)\s+"([^"]*)"\s+(-?\d+)""")
    }
}