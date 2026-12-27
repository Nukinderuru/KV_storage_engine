# Kotlin Key-Value Store

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![JVM](https://img.shields.io/badge/JVM-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Data Structures](https://img.shields.io/badge/Data_Structures-2563EB?style=for-the-badge)
![Algorithms](https://img.shields.io/badge/Algorithms-059669?style=for-the-badge)

A lightweight **in-memory key-value storage engine** written in Kotlin, featuring three interchangeable storage implementations based on fundamental data structures:

- Hash Table
- AVL Tree (self-balancing binary search tree)
- B+ Tree

The project explores the internal mechanics of key-value databases, algorithmic trade-offs, data structure invariants, record expiration, and storage abstraction design.

A Redis-inspired command-line interface provides a unified way to interact with different storage backends.

---

## Features

- Three custom storage backends with a common API
- Key-based record insertion, retrieval, update and deletion
- Partial record updates
- Time-to-live (TTL) and record expiration
- Key renaming
- Attribute-based record search with optional filters
- Full storage traversal
- File import and export
- Interactive command-line interface
- Runtime selection of the storage backend
- Unit testing of storage operations and data structures

---

## Architecture

The project separates the storage contract from its underlying data structures, allowing different implementations to provide the same functionality through a unified API.

```mermaid
flowchart TD
    User([User]) --> CLI[Command-Line Interface]
    CLI --> API[Common Storage API]

    API --> HT[Hash Table]
    API --> AVL[AVL Tree]
    API --> BPT[B+ Tree]

    HT --> RAM[(In-Memory Records)]
    AVL --> RAM
    BPT --> RAM

    File[Data File] -->|UPLOAD| CLI
    CLI -->|EXPORT| File
```

Each backend implements the same storage operations while maintaining its own internal organization, search strategy and structural invariants.

This makes it possible to switch between implementations without changing the user-facing command interface.

---

## Storage Implementations

### 1. Hash Table

A hash-based storage implementation optimized for exact key lookups.

Keys are mapped to bucket indices using a hash function. Collisions are resolved by the table's collision-handling mechanism.

```mermaid
flowchart LR
    K["String key"] --> H["Hash function"]
    H --> I["Bucket index"]
    I --> B["Bucket"]
    B --> E["Key comparison"]
    E --> V["Student record"]
```

**Key concepts:**

- Hash functions
- Bucket indexing
- Collision resolution
- Load factor
- Resizing and rehashing
- Expected constant-time key-based operations

Hash tables provide efficient exact-match lookups but do not inherently maintain key ordering.

### 2. AVL Tree

A self-balancing binary search tree that maintains logarithmic height through local rotations.

Each node stores a key-value pair and maintains the AVL balance invariant:

```
|height(left) - height(right)| <= 1
```

```mermaid
flowchart TD
    A["40"] --> B["20"]
    A --> C["60"]
    B --> D["10"]
    B --> E["30"]
    C --> F["50"]
    C --> G["70"]
```

**Key concepts:**

- Binary search tree invariants
- Node height tracking
- Balance factors
- Single and double rotations
- Recursive insertion and deletion
- In-order traversal
- Guaranteed logarithmic key-based operations

Unlike hash tables, AVL trees maintain keys in sorted order and provide predictable worst-case performance.

#### AVL balancing

A right rotation restores balance without violating the binary search tree ordering.

```mermaid
flowchart LR
    subgraph Before
        A["30"] --> B["20"]
        B --> C["10"]
    end

    subgraph After
        D["20"] --> E["10"]
        D --> F["30"]
    end

    Before -->|Right rotation| After
```

### 3. B+ Tree

A balanced multiway search tree inspired by indexing structures commonly used in database storage engines and file systems.

Unlike binary search trees, B+ trees store multiple keys per node and can have more than two children.

Internal nodes contain separator keys, while actual key-value records are stored exclusively in leaf nodes.

```mermaid
flowchart TD
    R["20 | 40"]

    R --> L1["5:A | 10:B"]
    R --> L2["20:C | 30:D"]
    R --> L3["40:E | 50:F"]

    L1 -. next .-> L2
    L2 -. next .-> L3

    classDef internal fill:#dbeafe,stroke:#2563eb,color:#1e3a8a
    classDef leaf fill:#dcfce7,stroke:#16a34a,color:#14532d

    class R internal
    class L1,L2,L3 leaf
```

**Key concepts:**

- Multiway search trees
- Separator keys
- Internal and leaf nodes
- Node capacity and minimum occupancy
- Node splitting
- Redistribution between sibling nodes
- Node merging
- Root expansion and contraction
- Linked leaf traversal

All leaves remain at the same depth, while a high branching factor keeps the tree shallow.

Although B+ trees are particularly suitable for disk-based indexing, this project explores their behavior in an in-memory environment.

---

## Data Structure Comparison

| Operation | Hash Table | AVL Tree | B+ Tree |
|---|---|---|---|
| Key lookup | O(1) expected | O(log n) | O(log n) |
| Insertion | O(1) expected, amortized | O(log n) | O(log n) |
| Deletion | O(1) expected | O(log n) | O(log n) |
| Worst-case lookup | O(n)* | O(log n) | O(log n) |
| Full traversal | O(n + m) | O(n) | O(n) |
| Value-based search | O(n + m) | O(n) | O(n) |
| Sorted keys | No | Yes | Yes |
| Range search capability | Inefficient | Efficient | Efficient |
| Space complexity | O(n + m) | O(n) | O(n) |

Where:

- `n` — number of stored records
- `m` — hash table capacity

\* Worst-case complexity for a conventional hash table without additional collision-chain optimizations.

The B+ tree complexities assume a fixed node capacity. Hashing and key comparison costs are treated as constant for this comparison.

### Design Trade-offs

| Structure | Main advantage | Main trade-off |
|---|---|---|
| Hash Table | Fast exact-match lookups | Collisions and lack of ordering |
| AVL Tree | Predictable logarithmic performance | Rotation overhead |
| B+ Tree | High branching factor and efficient sequential access | More complex node management |

There is no universally optimal data structure. The best choice depends on the workload, access patterns, memory layout and ordering requirements.

---

## Data Model

The storage engine manages student records identified by unique string keys.

```mermaid
classDiagram
    class Entry {
        String key
    }

    class Student {
        String lastName
        String firstName
        Int birthYear
        String city
        Int coins
    }

    Entry --> Student : value
```

Each student record contains:

| Field | Type |
|---|---|
| Last name | String |
| First name | String |
| Year of birth | Int |
| City | String |
| Current coins | Int |

Conceptually, a stored record looks like this:

```text
student001 → {
    lastName:  "Ivanov",
    firstName: "Ivan",
    birthYear: 2000,
    city:      "Moscow",
    coins:     55
}
```

Records can optionally have a limited lifetime.

---

## Command-Line Interface

The interactive CLI allows users to select a storage backend and execute commands against it.

### Supported Commands

| Command | Description |
|---|---|
| `SET` | Create a key-value record with an optional expiration time |
| `GET` | Retrieve a record by key |
| `EXISTS` | Check whether a key exists |
| `DEL` | Delete a record |
| `UPDATE` | Update selected record fields |
| `KEYS` | Retrieve all existing keys |
| `RENAME` | Rename an existing key |
| `TTL` | Retrieve the remaining record lifetime |
| `FIND` | Find keys by matching record attributes |
| `SHOWALL` | Display all current records |
| `UPLOAD` | Import records from a file |
| `EXPORT` | Export records to a file |

### Basic Operations

Create a record:

```text
SET student001 Ivanov Ivan 2000 Moscow 55
> OK
```

Retrieve a record:

```text
GET student001
> Ivanov Ivan 2000 Moscow 55
```

Check whether a key exists:

```text
EXISTS student001
> true
```

Delete a record:

```text
DEL student001
> true
```

Retrieve a missing record:

```text
GET student001
> (null)
```

### Partial Updates

The `UPDATE` command supports selective field modification.

A dash (`-`) indicates that the corresponding field should remain unchanged.

```text
SET student001 Ivanov Ivan 2000 Moscow 55
> OK

UPDATE student001 - - - Kazan 120
> OK

GET student001
> Ivanov Ivan 2000 Kazan 120
```

### Record Expiration

The optional `EX` argument specifies the record lifetime in seconds.

```text
SET temporary Petrov Alex 2001 Moscow 100 EX 10
> OK

TTL temporary
> 7
```

Once the lifetime expires, the record is no longer available.

```text
GET temporary
> (null)
```

Records created without `EX` have an unlimited lifetime.

```mermaid
stateDiagram-v2
    [*] --> Active: SET
    Active --> Active: UPDATE / GET
    Active --> Expired: TTL elapsed
    Active --> Deleted: DEL
    Expired --> [*]
    Deleted --> [*]
```

### Attribute-Based Search

The `FIND` command searches records by their values rather than their keys.

Any field can be omitted using `-`.

Find all students with the last name Ivanov:

```text
FIND Ivanov - - - -
```

Find students living in Moscow:

```text
FIND - - - Moscow -
```

Find students born in 2000 with exactly 55 coins:

```text
FIND - - 2000 - 55
```

Without secondary indexes, attribute-based search requires a full storage scan regardless of the selected backend.

### Key Renaming

```text
RENAME student001 student002
> OK

GET student001
> (null)

GET student002
> Ivanov Ivan 2000 Kazan 120
```

Since the physical location of a record depends on its key, renaming must preserve the structural invariants of the underlying storage implementation.

---

## File Import and Export

The application supports bulk data loading and exporting current records to a text file.

### File Format

Each line represents a single key-value record:

```text
student0001 "Ivanov" "Ivan" 2000 "Moscow" 55
student0002 "Petrov" "Alex" 1999 "Kazan" 120
student0003 "Smirnova" "Anna" 2002 "Tver" 340
```

The format is:

```text
<key> "<lastName>" "<firstName>" <birthYear> "<city>" <coins>
```

### Import

```text
UPLOAD ./data/students.dat
> OK 750
```

### Export

```text
EXPORT ./data/export.dat
> OK 750
```

Both commands report the number of imported or exported records.

File import and export provide explicit data transfer capabilities. The storage itself remains in-memory rather than a persistent disk-based database.

---

## Performance Analysis

The project provides a foundation for investigating the practical performance differences between storage implementations.

Relevant workloads include:

| Workload | Operation |
|---|---|
| Random key lookup | GET |
| Record insertion | SET |
| Record deletion | DEL |
| Full storage traversal | SHOWALL |
| Attribute-based search | FIND |

A comparative benchmark can be organized around configurable dataset sizes, randomly generated records, repeated operations and average execution times.

Theoretical expectations:

- Hash tables generally perform well on exact-match lookups.
- AVL trees provide stable logarithmic performance.
- B+ trees reduce tree depth through a higher branching factor.
- Full scans remain linear in the number of records, with additional bucket traversal costs for hash tables.
- Actual performance depends on allocation costs, memory locality, dataset size and access patterns.

---

## Testing

The testing strategy focuses on both public storage behavior and internal data structure correctness.

### Common Storage Tests

- Empty storage operations
- Record insertion and retrieval
- Record deletion
- Duplicate key handling
- Partial updates
- Key renaming
- Record expiration
- Attribute-based search
- File import and export

### Hash Table Tests

- Hash collisions
- Bucket indexing
- Collision resolution
- Resizing and rehashing
- Record preservation after resizing

### AVL Tree Tests

- BST ordering invariant
- AVL balance invariant
- Node height consistency
- LL, RR, LR and RL rotation cases
- Deletion of nodes with zero, one or two children
- Sequential and reverse-order insertion

### B+ Tree Tests

- Separator key consistency
- Node occupancy constraints
- Leaf and internal node splitting
- Sibling redistribution
- Node merging
- Root expansion and contraction
- Uniform leaf depth
- Leaf traversal consistency

---

## Technologies

| Technology | Purpose |
|---|---|
| Kotlin | Core implementation |
| JVM | Runtime environment |
| Make | Build and test automation |
| Unit testing | Functional and structural verification |
| Mermaid | Architecture and algorithm visualization |

---

## Build and Test

The project specification defines the following Makefile targets:

```bash
make all
```

Build the project.

```bash
make tests
```

Run the test suite.

Individual storage implementations:

```bash
make hash_table
make self_balancing_binary_search_tree
make b_plus_tree
```

Clean generated build artifacts:

```bash
make clean
```

---

## Learning Objectives

This project was developed to explore:

- Internal mechanics of key-value databases
- Implementation of fundamental data structures from scratch
- Algorithmic time and space complexity
- Self-balancing search trees
- Multiway tree indexing
- Storage abstraction and interchangeable implementations
- Record lifecycle and expiration management
- Command parsing and input validation
- File-based data exchange
- Data structure invariants and systematic testing
- Practical performance trade-offs

---

## Scope and Limitations

This is an educational storage engine focused on data structures and storage algorithms rather than a production-ready database.

It does not aim to provide distributed replication, ACID transactions, automatic durable persistence or network-based database access.

---

## Project Background

Developed as an educational project at School 21.
