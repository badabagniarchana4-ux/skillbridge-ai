package com.example.data

import com.example.model.QuizQuestion
import com.example.model.QuizSubjectOption

object QuizQuestionBank {

    val subjects: List<QuizSubjectOption> = listOf(
        QuizSubjectOption(
            topicKey = "dsa",
            title = "Data Structures",
            shortCode = "DSA",
            description = "Trees, graphs, heaps, hashing, and complexity analysis.",
            questionCount = 10,
            estimatedMinutes = 8
        ),
        QuizSubjectOption(
            topicKey = "dp",
            title = "Dynamic Programming",
            shortCode = "DP",
            description = "Memoization, tabulation, state transitions, and optimization.",
            questionCount = 10,
            estimatedMinutes = 10
        ),
        QuizSubjectOption(
            topicKey = "os",
            title = "Operating Systems",
            shortCode = "OS",
            description = "Processes, deadlocks, semaphores, scheduling, and memory.",
            questionCount = 10,
            estimatedMinutes = 8
        ),
        QuizSubjectOption(
            topicKey = "ml",
            title = "Machine Learning",
            shortCode = "ML",
            description = "Backpropagation, regularization, metrics, and models.",
            questionCount = 10,
            estimatedMinutes = 9
        ),
        QuizSubjectOption(
            topicKey = "dbms",
            title = "Database Systems",
            shortCode = "DBMS",
            description = "Normalization, ACID transactions, indexing, and SQL.",
            questionCount = 10,
            estimatedMinutes = 8
        ),
        QuizSubjectOption(
            topicKey = "cn",
            title = "Computer Networks",
            shortCode = "CN",
            description = "TCP/IP, congestion control, routing, DNS, and HTTP.",
            questionCount = 10,
            estimatedMinutes = 8
        ),
        QuizSubjectOption(
            topicKey = "all",
            title = "Mixed Diagnostic",
            shortCode = "ALL",
            description = "10 balanced questions spanning all 6 CS subjects.",
            questionCount = 10,
            estimatedMinutes = 10
        )
    )

    val allQuestions: List<QuizQuestion> = listOf(
        // ==================== DATA STRUCTURES (10) ====================
        QuizQuestion(
            id = "dsa_1",
            topicKey = "dsa",
            topicLabel = "Data Structures",
            subTopic = "Graph Traversal",
            difficulty = "Core",
            prerequisiteSkills = listOf("Queues & FIFO", "Adjacency Lists", "Graph Basics"),
            prompt = "Which traversal algorithm guarantees the shortest path (fewest edges) in an unweighted graph?",
            options = listOf(
                "Depth-First Search (DFS)",
                "Breadth-First Search (BFS)",
                "In-order traversal",
                "Topological sort"
            ),
            correctIndex = 1,
            explanation = "BFS visits vertices layer by layer in non-decreasing distance from the source, guaranteeing minimum edge count for unweighted graphs."
        ),
        QuizQuestion(
            id = "dsa_2",
            topicKey = "dsa",
            topicLabel = "Data Structures",
            subTopic = "Binary Search Trees",
            difficulty = "Core",
            prerequisiteSkills = listOf("Recursion", "Binary Trees", "Tree Traversal"),
            prompt = "Which traversal of a valid Binary Search Tree (BST) always visits keys in sorted ascending order?",
            options = listOf("Pre-order", "Post-order", "In-order", "Level-order"),
            correctIndex = 2,
            explanation = "In-order traversal visits Left → Root → Right, which naturally outputs every BST node in ascending order."
        ),
        QuizQuestion(
            id = "dsa_3",
            topicKey = "dsa",
            topicLabel = "Data Structures",
            subTopic = "Heaps & Priority Queues",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Complete Binary Trees", "Array Indexing", "Big-O Analysis"),
            prompt = "What is the time complexity of building a binary heap from an unsorted array of n elements using Floyd's heapify?",
            options = listOf("O(n)", "O(n log n)", "O(log n)", "O(n²)"),
            correctIndex = 0,
            explanation = "Most nodes live near the bottom of the tree and sift down only a few levels, yielding a tight linear bound of O(n)."
        ),
        QuizQuestion(
            id = "dsa_4",
            topicKey = "dsa",
            topicLabel = "Data Structures",
            subTopic = "Hash Tables",
            difficulty = "Core",
            prerequisiteSkills = listOf("Hash Functions", "Load Factor", "Collision Handling"),
            prompt = "Which technique resolves hash collisions by linking multiple entries inside a bucket at the same index?",
            options = listOf("Quadratic probing", "Separate chaining", "Double hashing", "Linear probing"),
            correctIndex = 1,
            explanation = "Separate chaining maintains a linked list or small bucket at each array slot to store colliding keys."
        ),
        QuizQuestion(
            id = "dsa_5",
            topicKey = "dsa",
            topicLabel = "Data Structures",
            subTopic = "AVL Trees",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Binary Search Trees", "Tree Height", "Rotations"),
            prompt = "What is the allowed balance factor (height(left) - height(right)) for every node in a valid AVL tree?",
            options = listOf("0 only", "-1, 0, or +1", "-2 to +2", "Any non-negative value"),
            correctIndex = 1,
            explanation = "AVL trees keep |height(left) - height(right)| ≤ 1 at every node to enforce O(log n) worst-case height."
        ),
        QuizQuestion(
            id = "dsa_6",
            topicKey = "dsa",
            topicLabel = "Data Structures",
            subTopic = "Stacks & Expressions",
            difficulty = "Core",
            prerequisiteSkills = listOf("Stacks & LIFO", "Operator Precedence"),
            prompt = "Which data structure is primarily used to evaluate postfix (Reverse Polish) arithmetic expressions?",
            options = listOf("Queue", "Stack", "Trie", "Disjoint Set"),
            correctIndex = 1,
            explanation = "Operands are pushed onto a stack; whenever an operator appears, the top two operands are popped, evaluated, and pushed back."
        ),
        QuizQuestion(
            id = "dsa_7",
            topicKey = "dsa",
            topicLabel = "Data Structures",
            subTopic = "Shortest Paths",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Priority Queues", "Greedy Algorithms", "Weighted Graphs"),
            prompt = "When does Dijkstra's shortest-path algorithm fail to guarantee correct results?",
            options = listOf(
                "When the graph is undirected",
                "When the graph contains negative edge weights",
                "When the graph is disconnected",
                "When there are duplicate edge weights"
            ),
            correctIndex = 1,
            explanation = "Dijkstra assumes once a node is settled its shortest distance cannot decrease; negative edge weights break that greedy invariant."
        ),
        QuizQuestion(
            id = "dsa_8",
            topicKey = "dsa",
            topicLabel = "Data Structures",
            subTopic = "Disjoint Set Union",
            difficulty = "Hard",
            prerequisiteSkills = listOf("Tree Representation", "Amortized Analysis"),
            prompt = "Combining union by rank with path compression gives Disjoint Set Union operations what amortized time complexity?",
            options = listOf("O(log n)", "O(√n)", "O(α(n)) — nearly constant", "O(n)"),
            correctIndex = 2,
            explanation = "The inverse Ackermann function α(n) grows so slowly that it stays ≤ 4 for all practical input sizes."
        ),
        QuizQuestion(
            id = "dsa_9",
            topicKey = "dsa",
            topicLabel = "Data Structures",
            subTopic = "Tries",
            difficulty = "Medium",
            prerequisiteSkills = listOf("String Indexing", "Tree Nodes"),
            prompt = "What is the time complexity to search for a word of length L in a prefix Trie containing N words?",
            options = listOf("O(L)", "O(N)", "O(log N)", "O(N × L)"),
            correctIndex = 0,
            explanation = "Lookup traverses at most one edge per character in the query word, independent of how many total words are stored."
        ),
        QuizQuestion(
            id = "dsa_10",
            topicKey = "dsa",
            topicLabel = "Data Structures",
            subTopic = "Sorting Stability",
            difficulty = "Core",
            prerequisiteSkills = listOf("Sorting Algorithms", "Divide & Conquer"),
            prompt = "Which sorting algorithm has O(n log n) worst-case time complexity AND is stable by default?",
            options = listOf("Quick Sort", "Heap Sort", "Merge Sort", "Selection Sort"),
            correctIndex = 2,
            explanation = "Merge Sort always divides arrays evenly into halves for O(n log n) time and preserves relative order of equal keys when merging."
        ),

        // ==================== DYNAMIC PROGRAMMING (10) ====================
        QuizQuestion(
            id = "dp_1",
            topicKey = "dp",
            topicLabel = "Dynamic Programming",
            subTopic = "Core Foundations",
            difficulty = "Core",
            prerequisiteSkills = listOf("Recursion", "Time Complexity", "Problem Decomposition"),
            prompt = "Which two properties guarantee that a problem can be solved efficiently with Dynamic Programming?",
            options = listOf(
                "Greedy choice and randomized input distribution",
                "Optimal substructure and overlapping subproblems",
                "Sorted input array and constant auxiliary memory",
                "Strictly binary branching and acyclic graph coloring"
            ),
            correctIndex = 1,
            explanation = "Optimal substructure combines subproblem optima into global optima, while overlapping subproblems let caching avoid recomputation."
        ),
        QuizQuestion(
            id = "dp_2",
            topicKey = "dp",
            topicLabel = "Dynamic Programming",
            subTopic = "0/1 Knapsack",
            difficulty = "Medium",
            prerequisiteSkills = listOf("2D Arrays", "Recurrence Relations", "State Design"),
            prompt = "In the 0/1 Knapsack bottom-up DP table with n items and capacity W, what is the standard time complexity?",
            options = listOf("O(n log W)", "O(2^n)", "O(n × W)", "O(n + W)"),
            correctIndex = 2,
            explanation = "Filling an (n + 1) × (W + 1) table requires O(1) work per cell to compare taking or skipping item i."
        ),
        QuizQuestion(
            id = "dp_3",
            topicKey = "dp",
            topicLabel = "Dynamic Programming",
            subTopic = "Memoization vs Tabulation",
            difficulty = "Core",
            prerequisiteSkills = listOf("Recursion Call Stack", "Hash Maps / Arrays"),
            prompt = "What is the main advantage of bottom-up tabulation over top-down memoization?",
            options = listOf(
                "It never computes unnecessary unreachable states",
                "It avoids recursion stack overflow overhead",
                "It always runs in O(log n) space",
                "It works without defining base cases"
            ),
            correctIndex = 1,
            explanation = "Tabulation uses iterative loops instead of recursive calls, eliminating function-call overhead and stack-overflow risk."
        ),
        QuizQuestion(
            id = "dp_4",
            topicKey = "dp",
            topicLabel = "Dynamic Programming",
            subTopic = "Space Optimization",
            difficulty = "Medium",
            prerequisiteSkills = listOf("1D State Compression", "0/1 Knapsack"),
            prompt = "When optimizing 0/1 Knapsack from a 2D array to a single 1D array of size W+1, how must capacity w iterate?",
            options = listOf(
                "Forward from 0 to W",
                "Backward from W down to weight[i]",
                "In random order",
                "Only across even indices"
            ),
            correctIndex = 1,
            explanation = "Iterating backward ensures each item is considered at most once per row instead of reusing updated values from the same item."
        ),
        QuizQuestion(
            id = "dp_5",
            topicKey = "dp",
            topicLabel = "Dynamic Programming",
            subTopic = "Longest Common Subsequence",
            difficulty = "Medium",
            prerequisiteSkills = listOf("String Indexing", "2D DP Tables"),
            prompt = "If s1[i-1] == s2[j-1] in Longest Common Subsequence (LCS), what is dp[i][j]?",
            options = listOf(
                "max(dp[i-1][j], dp[i][j-1])",
                "1 + dp[i-1][j-1]",
                "dp[i-1][j] + dp[i][j-1]",
                "min(dp[i-1][j], dp[i][j-1])"
            ),
            correctIndex = 1,
            explanation = "Matching characters extend the best common subsequence of the preceding prefixes by 1."
        ),
        QuizQuestion(
            id = "dp_6",
            topicKey = "dp",
            topicLabel = "Dynamic Programming",
            subTopic = "Longest Increasing Subsequence",
            difficulty = "Hard",
            prerequisiteSkills = listOf("Binary Search", "Patience Sorting", "1D DP"),
            prompt = "What is the optimal time complexity to compute the length of the Longest Increasing Subsequence (LIS)?",
            options = listOf("O(n²)", "O(n log n)", "O(n)", "O(2^n)"),
            correctIndex = 1,
            explanation = "Maintaining minimal tail elements and updating via binary search reduces standard O(n²) DP to O(n log n)."
        ),
        QuizQuestion(
            id = "dp_7",
            topicKey = "dp",
            topicLabel = "Dynamic Programming",
            subTopic = "Coin Change",
            difficulty = "Core",
            prerequisiteSkills = listOf("Unbounded Knapsack", "Initialization Sentinels"),
            prompt = "When solving minimum-coins Coin Change bottom-up, how should dp[0] and dp[1..amount] be initialized?",
            options = listOf(
                "dp[0] = 1, others = 0",
                "dp[0] = 0, others = ∞ (e.g., amount + 1)",
                "All entries = -1",
                "All entries = amount"
            ),
            correctIndex = 1,
            explanation = "Making amount 0 requires 0 coins, while unreachable totals start at a large sentinel so min() updates correctly."
        ),
        QuizQuestion(
            id = "dp_8",
            topicKey = "dp",
            topicLabel = "Dynamic Programming",
            subTopic = "Edit Distance",
            difficulty = "Medium",
            prerequisiteSkills = listOf("String DP", "Recurrence Relations"),
            prompt = "In Levenshtein Edit Distance, which three operations correspond to dp[i-1][j], dp[i][j-1], and dp[i-1][j-1]?",
            options = listOf(
                "Shift, rotate, swap",
                "Delete, insert, replace",
                "Append, hash, compare",
                "Split, merge, reverse"
            ),
            correctIndex = 1,
            explanation = "Moving from (i-1,j) deletes a character, from (i,j-1) inserts one, and from (i-1,j-1) replaces a mismatched character."
        ),
        QuizQuestion(
            id = "dp_9",
            topicKey = "dp",
            topicLabel = "Dynamic Programming",
            subTopic = "Kadane's Algorithm",
            difficulty = "Core",
            prerequisiteSkills = listOf("Subarray Optimization", "Greedy / DP Duality"),
            prompt = "Kadane's algorithm solves Maximum Subarray Sum by deciding at each index i:",
            options = listOf(
                "Whether to sort the prefix array",
                "Whether to start fresh at nums[i] or extend the previous best subarray ending at i-1",
                "Whether to drop all negative numbers globally",
                "Whether to split the array into halves"
            ),
            correctIndex = 1,
            explanation = "The transition currMax = max(nums[i], currMax + nums[i]) captures the best contiguous sum ending at i in O(n) time and O(1) space."
        ),
        QuizQuestion(
            id = "dp_10",
            topicKey = "dp",
            topicLabel = "Dynamic Programming",
            subTopic = "State Transitions",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Recurrence Relations", "Boundary Cases"),
            prompt = "In the House Robber problem (cannot rob adjacent houses), what is the transition for dp[i]?",
            options = listOf(
                "dp[i] = dp[i-1] + nums[i]",
                "dp[i] = max(dp[i-1], dp[i-2] + nums[i])",
                "dp[i] = min(dp[i-1], dp[i-2]) + nums[i]",
                "dp[i] = dp[i-2] + dp[i-3]"
            ),
            correctIndex = 1,
            explanation = "At house i you either skip it (keep dp[i-1]) or rob it and add the best result up to house i-2."
        ),

        // ==================== OPERATING SYSTEMS (10) ====================
        QuizQuestion(
            id = "os_1",
            topicKey = "os",
            topicLabel = "Operating Systems",
            subTopic = "Deadlocks",
            difficulty = "Core",
            prerequisiteSkills = listOf("Resource Allocation", "Process States"),
            prompt = "Which of the following is NOT one of the four Coffman conditions required for a deadlock?",
            options = listOf(
                "Mutual exclusion",
                "Hold and wait",
                "Preemptive scheduling",
                "Circular wait"
            ),
            correctIndex = 2,
            explanation = "Deadlock requires *no* preemption; if the OS can reclaim held resources, circular wait can be broken."
        ),
        QuizQuestion(
            id = "os_2",
            topicKey = "os",
            topicLabel = "Operating Systems",
            subTopic = "Semaphores",
            difficulty = "Hard",
            prerequisiteSkills = listOf("Concurrency Basics", "Critical Section Problem"),
            prompt = "In the Producer-Consumer bounded-buffer problem of size N, how should the `empty` semaphore be initialized?",
            options = listOf("0", "1", "N", "N - 1"),
            correctIndex = 2,
            explanation = "Initially all N buffer slots are empty, so producers can proceed up to N times before blocking."
        ),
        QuizQuestion(
            id = "os_3",
            topicKey = "os",
            topicLabel = "Operating Systems",
            subTopic = "CPU Scheduling",
            difficulty = "Core",
            prerequisiteSkills = listOf("Turnaround Time", "Waiting Time", "Ready Queue"),
            prompt = "Which CPU scheduling algorithm minimizes average waiting time (ignoring preemption overhead)?",
            options = listOf("First-Come First-Served", "Round Robin", "Shortest Job First (SJF)", "Static Priority"),
            correctIndex = 2,
            explanation = "Running shorter bursts first prevents long jobs from delaying many short ones (eliminating the convoy effect)."
        ),
        QuizQuestion(
            id = "os_4",
            topicKey = "os",
            topicLabel = "Operating Systems",
            subTopic = "Virtual Memory",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Paging", "Memory Hierarchy", "Locality of Reference"),
            prompt = "What causes memory thrashing in a virtual memory system?",
            options = listOf(
                "Excessive physical RAM compared to process size",
                "Processes spending more time swapping pages than executing instructions",
                "Disabling CPU instruction caches",
                "Using fixed-size page frames"
            ),
            correctIndex = 1,
            explanation = "When active working sets exceed available RAM frames, continuous page faults drastically drop CPU utilization."
        ),
        QuizQuestion(
            id = "os_5",
            topicKey = "os",
            topicLabel = "Operating Systems",
            subTopic = "Address Translation",
            difficulty = "Core",
            prerequisiteSkills = listOf("Paging", "Hardware Caching"),
            prompt = "What is the role of the Translation Lookaside Buffer (TLB)?",
            options = listOf(
                "Store swapped-out disk blocks",
                "Cache recent virtual-to-physical page table translations",
                "Manage mutex lock ownership",
                "Schedule interrupts across CPU cores"
            ),
            correctIndex = 1,
            explanation = "The TLB is a fast associative hardware cache that avoids extra memory accesses for page table lookups."
        ),
        QuizQuestion(
            id = "os_6",
            topicKey = "os",
            topicLabel = "Operating Systems",
            subTopic = "Mutex vs Semaphore",
            difficulty = "Core",
            prerequisiteSkills = listOf("Thread Synchronization", "Ownership Semantics"),
            prompt = "Which key property distinguishes a mutex from a counting semaphore?",
            options = listOf(
                "Mutexes allow multiple threads inside the critical section simultaneously",
                "A mutex enforces ownership: only the thread that locked it should unlock it",
                "Semaphores cannot be used between threads",
                "Mutexes are only used in user-space Python scripts"
            ),
            correctIndex = 1,
            explanation = "Mutexes protect mutual exclusion with lock ownership, while semaphores signal counts across cooperating threads."
        ),
        QuizQuestion(
            id = "os_7",
            topicKey = "os",
            topicLabel = "Operating Systems",
            subTopic = "Page Replacement",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Virtual Memory", "FIFO / LRU"),
            prompt = "Which anomaly describes increasing page faults when giving a process MORE frames under FIFO replacement?",
            options = listOf("Amdahl's Law", "Belady's Anomaly", "Conway's Effect", "Priority Inversion"),
            correctIndex = 1,
            explanation = "FIFO is not a stack algorithm, so allocating more frames can counter-intuitively raise page faults for certain reference strings."
        ),
        QuizQuestion(
            id = "os_8",
            topicKey = "os",
            topicLabel = "Operating Systems",
            subTopic = "Deadlock Avoidance",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Safe State", "Resource Requests"),
            prompt = "Banker's Algorithm permits a resource request only if granting it leaves the system in a:",
            options = listOf("Preempted state", "Safe state with at least one safe completion sequence", "Starved state", "Thrashing state"),
            correctIndex = 1,
            explanation = "A safe state guarantees some ordering exists where every process can obtain remaining resources and finish cleanly."
        ),
        QuizQuestion(
            id = "os_9",
            topicKey = "os",
            topicLabel = "Operating Systems",
            subTopic = "Threads vs Processes",
            difficulty = "Core",
            prerequisiteSkills = listOf("Memory Layout", "Context Switching"),
            prompt = "Which resource is NOT shared among threads belonging to the same process?",
            options = listOf("Heap memory", "Open file descriptors", "Thread call stack and registers", "Global variables"),
            correctIndex = 2,
            explanation = "Each thread tracks its own execution path with a private stack, program counter, and register set."
        ),
        QuizQuestion(
            id = "os_10",
            topicKey = "os",
            topicLabel = "Operating Systems",
            subTopic = "Critical Section",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Mutual Exclusion", "Process Synchronization"),
            prompt = "Which requirement prevents a waiting process from being indefinitely bypassed by others entering a critical section?",
            options = listOf("Mutual exclusion", "Bounded waiting", "Aging", "Fragmentation"),
            correctIndex = 1,
            explanation = "Bounded waiting places a finite limit on how many times other processes may enter before a waiting process gets its turn."
        ),

        // ==================== MACHINE LEARNING (10) ====================
        QuizQuestion(
            id = "ml_1",
            topicKey = "ml",
            topicLabel = "Machine Learning",
            subTopic = "Backpropagation",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Chain Rule", "Derivatives", "Activation Functions"),
            prompt = "Why does the Sigmoid activation frequently cause vanishing gradients in deep neural networks?",
            options = listOf(
                "Its derivative peaks at 0.25 and approaches 0 for extreme inputs",
                "It outputs negative values that cancel weights",
                "It cannot be differentiated at x = 0",
                "It doubles the gradient norm at each layer"
            ),
            correctIndex = 0,
            explanation = "Repeatedly multiplying derivatives ≤ 0.25 during backprop shrinks gradients exponentially toward zero in early layers."
        ),
        QuizQuestion(
            id = "ml_2",
            topicKey = "ml",
            topicLabel = "Machine Learning",
            subTopic = "Gradient Descent",
            difficulty = "Core",
            prerequisiteSkills = listOf("Partial Derivatives", "Loss Functions"),
            prompt = "What happens during gradient descent if the learning rate is set far too high?",
            options = listOf(
                "Guaranteed convergence in one epoch",
                "Loss may overshoot the minimum and oscillate or diverge",
                "Gradients scale automatically to zero",
                "Regularization strength doubles"
            ),
            correctIndex = 1,
            explanation = "Large update steps leap past the minimum valley, causing instability and divergence."
        ),
        QuizQuestion(
            id = "ml_3",
            topicKey = "ml",
            topicLabel = "Machine Learning",
            subTopic = "Bias-Variance Tradeoff",
            difficulty = "Core",
            prerequisiteSkills = listOf("Overfitting & Underfitting", "Model Complexity"),
            prompt = "A model with 99% training accuracy but 61% validation accuracy is most likely suffering from:",
            options = listOf("High bias (underfitting)", "High variance (overfitting)", "Perfect generalization", "Label leakage in test set"),
            correctIndex = 1,
            explanation = "Memorizing training noise yields low training error but poor performance on unseen validation examples."
        ),
        QuizQuestion(
            id = "ml_4",
            topicKey = "ml",
            topicLabel = "Machine Learning",
            subTopic = "Regularization",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Linear Models", "Loss Optimization", "Norms"),
            prompt = "How does L1 (Lasso) regularization differ from L2 (Ridge) regularization?",
            options = listOf(
                "L1 encourages sparsity by driving some weights exactly to zero",
                "L1 only applies to neural network bias terms",
                "L2 deletes training examples automatically",
                "L1 prevents gradient computation"
            ),
            correctIndex = 0,
            explanation = "The absolute-value penalty creates sharp corners along axes, performing implicit feature selection."
        ),
        QuizQuestion(
            id = "ml_5",
            topicKey = "ml",
            topicLabel = "Machine Learning",
            subTopic = "Evaluation Metrics",
            difficulty = "Core",
            prerequisiteSkills = listOf("Confusion Matrix", "Class Imbalance"),
            prompt = "For a rare disease detector where missing positive cases is costly, which metric is most critical to maximize?",
            options = listOf("Raw accuracy", "Recall (Sensitivity)", "Training loss", "R² score"),
            correctIndex = 1,
            explanation = "Recall = TP / (TP + FN) measures how many actual positive cases the model catches, reducing dangerous false negatives."
        ),
        QuizQuestion(
            id = "ml_6",
            topicKey = "ml",
            topicLabel = "Machine Learning",
            subTopic = "Ensemble Methods",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Decision Trees", "Bias-Variance Tradeoff"),
            prompt = "Random Forests reduce model variance primarily by combining:",
            options = listOf(
                "A single deeply pruned tree with PCA",
                "Bagging (bootstrapped samples) with random feature subsets at each split",
                "Sequential gradient-boosted stumps only",
                "k-Means clusters labeled by mode"
            ),
            correctIndex = 1,
            explanation = "Decorrelating trees via random feature sampling makes averaging dramatically more stable than any individual tree."
        ),
        QuizQuestion(
            id = "ml_7",
            topicKey = "ml",
            topicLabel = "Machine Learning",
            subTopic = "Feature Scaling",
            difficulty = "Core",
            prerequisiteSkills = listOf("Euclidean Distance", "Normalization"),
            prompt = "Which algorithm is MOST sensitive to unscaled features with vastly different numeric ranges?",
            options = listOf("Decision Tree", "Random Forest", "k-Nearest Neighbors (k-NN)", "Gradient Boosted Trees"),
            correctIndex = 2,
            explanation = "Distance-based models like k-NN let large-magnitude features dominate Euclidean distance unless standardized."
        ),
        QuizQuestion(
            id = "ml_8",
            topicKey = "ml",
            topicLabel = "Machine Learning",
            subTopic = "Neural Networks",
            difficulty = "Core",
            prerequisiteSkills = listOf("Activation Functions", "Backpropagation"),
            prompt = "What is the derivative of ReLU(x) = max(0, x) for any strictly positive input x > 0?",
            options = listOf("0", "0.25", "1", "x"),
            correctIndex = 2,
            explanation = "A constant slope of 1 for positive activations helps preserve gradient magnitude across deep layers."
        ),
        QuizQuestion(
            id = "ml_9",
            topicKey = "ml",
            topicLabel = "Machine Learning",
            subTopic = "Cross-Validation",
            difficulty = "Core",
            prerequisiteSkills = listOf("Train/Val Splits", "Hyperparameter Tuning"),
            prompt = "Why is k-fold cross-validation preferred over a single train/validation split on small datasets?",
            options = listOf(
                "It eliminates the need for a held-out test set",
                "It reduces evaluation variance by averaging performance across k different folds",
                "It speeds up training by k times",
                "It guarantees zero overfitting"
            ),
            correctIndex = 1,
            explanation = "Every sample gets used for both training and validation across folds, giving a much more reliable generalization estimate."
        ),
        QuizQuestion(
            id = "ml_10",
            topicKey = "ml",
            topicLabel = "Machine Learning",
            subTopic = "Dimensionality Reduction",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Eigenvalues & Eigenvectors", "Variance"),
            prompt = "Principal Component Analysis (PCA) chooses the first principal component to maximize:",
            options = listOf(
                "Classification accuracy directly",
                "Captured variance along an orthogonal projection direction",
                "Number of nonzero feature weights",
                "Euclidean distance between outliers only"
            ),
            correctIndex = 1,
            explanation = "The eigenvector of the covariance matrix with the largest eigenvalue captures the maximum variance in the data."
        ),

        // ==================== DATABASE SYSTEMS (10) ====================
        QuizQuestion(
            id = "dbms_1",
            topicKey = "dbms",
            topicLabel = "Database Systems",
            subTopic = "Normalization",
            difficulty = "Core",
            prerequisiteSkills = listOf("Functional Dependencies", "Candidate Keys"),
            prompt = "What defines Third Normal Form (3NF) on top of 2NF?",
            options = listOf(
                "All tables use UUID primary keys",
                "No non-prime attribute is transitively dependent on a candidate key",
                "Foreign keys are replaced with JSON arrays",
                "Queries always run with hash joins"
            ),
            correctIndex = 1,
            explanation = "Removing transitive dependencies minimizes redundancy and prevents update/delete anomalies."
        ),
        QuizQuestion(
            id = "dbms_2",
            topicKey = "dbms",
            topicLabel = "Database Systems",
            subTopic = "ACID Properties",
            difficulty = "Core",
            prerequisiteSkills = listOf("Transactions", "Concurrency Control"),
            prompt = "Which ACID property ensures a committed bank transfer survives a sudden power failure?",
            options = listOf("Atomicity", "Consistency", "Isolation", "Durability"),
            correctIndex = 3,
            explanation = "Durability guarantees committed updates are persisted to non-volatile storage (e.g., via write-ahead logs)."
        ),
        QuizQuestion(
            id = "dbms_3",
            topicKey = "dbms",
            topicLabel = "Database Systems",
            subTopic = "Indexing",
            difficulty = "Medium",
            prerequisiteSkills = listOf("B+ Trees", "Range Queries", "Disk I/O"),
            prompt = "Why do relational databases overwhelmingly use B+ Trees instead of Hash indexes for general queries?",
            options = listOf(
                "Hash indexes cannot store integers",
                "B+ Trees keep keys sorted and support fast range queries (BETWEEN, ORDER BY)",
                "B+ Trees require zero extra storage",
                "Hash indexes are slower for equality lookups"
            ),
            correctIndex = 1,
            explanation = "Linked leaf nodes in a B+ Tree make range scans and ordered traversal dramatically faster than hashing."
        ),
        QuizQuestion(
            id = "dbms_4",
            topicKey = "dbms",
            topicLabel = "Database Systems",
            subTopic = "SQL Joins",
            difficulty = "Core",
            prerequisiteSkills = listOf("Relational Algebra", "Foreign Keys"),
            prompt = "What does a LEFT JOIN between tables A and B always include?",
            options = listOf(
                "Only rows that match in both A and B",
                "All rows from A with matched B columns (or NULL when no match exists)",
                "All unmatched rows from B only",
                "The Cartesian product of A and B"
            ),
            correctIndex = 1,
            explanation = "LEFT JOIN preserves every row from the left table and fills NULL placeholders for missing right-table matches."
        ),
        QuizQuestion(
            id = "dbms_5",
            topicKey = "dbms",
            topicLabel = "Database Systems",
            subTopic = "Concurrency Anomalies",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Isolation Levels", "Transactions"),
            prompt = "Reading uncommitted data that a concurrent transaction later rolls back is called a:",
            options = listOf("Phantom read", "Dirty read", "Lost update", "Deadlock"),
            correctIndex = 1,
            explanation = "A dirty read observes transient state that never officially committed, violating isolation."
        ),
        QuizQuestion(
            id = "dbms_6",
            topicKey = "dbms",
            topicLabel = "Database Systems",
            subTopic = "SQL Execution",
            difficulty = "Core",
            prerequisiteSkills = listOf("SQL Syntax", "Aggregation"),
            prompt = "Which clause filters aggregated groups AFTER a GROUP BY operation completes?",
            options = listOf("WHERE", "HAVING", "ORDER BY", "DISTINCT"),
            correctIndex = 1,
            explanation = "WHERE filters individual rows before grouping; HAVING filters groups produced by GROUP BY."
        ),
        QuizQuestion(
            id = "dbms_7",
            topicKey = "dbms",
            topicLabel = "Database Systems",
            subTopic = "BCNF",
            difficulty = "Hard",
            prerequisiteSkills = listOf("Functional Dependencies", "3NF", "Superkeys"),
            prompt = "A relational schema is in Boyce-Codd Normal Form (BCNF) when for every non-trivial dependency X → Y:",
            options = listOf(
                "Y is a primary key",
                "X is a superkey",
                "X and Y are both integers",
                "There are no foreign keys"
            ),
            correctIndex = 1,
            explanation = "BCNF strengthens 3NF by requiring every determinant X to be a superkey of the relation."
        ),
        QuizQuestion(
            id = "dbms_8",
            topicKey = "dbms",
            topicLabel = "Database Systems",
            subTopic = "Recovery",
            difficulty = "Medium",
            prerequisiteSkills = listOf("ACID Durability", "Transaction Logs"),
            prompt = "What is the purpose of Write-Ahead Logging (WAL) in database engines?",
            options = listOf(
                "Speed up SELECT * full table scans",
                "Record intended changes in a durable log before modifying data pages on disk",
                "Compress backups for cloud export",
                "Encrypt client SQL strings"
            ),
            correctIndex = 1,
            explanation = "WAL enables safe redo/undo crash recovery by guaranteeing the log reflects every change before data files are overwritten."
        ),
        QuizQuestion(
            id = "dbms_9",
            topicKey = "dbms",
            topicLabel = "Database Systems",
            subTopic = "Keys & Integrity",
            difficulty = "Core",
            prerequisiteSkills = listOf("Relational Model", "Constraints"),
            prompt = "Which constraint guarantees every non-null foreign key value references an existing primary key row?",
            options = listOf("Domain integrity", "Referential integrity", "Check constraint", "Unique index"),
            correctIndex = 1,
            explanation = "Referential integrity prevents orphaned child records across related tables."
        ),
        QuizQuestion(
            id = "dbms_10",
            topicKey = "dbms",
            topicLabel = "Database Systems",
            subTopic = "Query Optimization",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Composite Indexes", "B+ Trees"),
            prompt = "Given a composite index on (department, graduation_year), which WHERE filter can use the leftmost prefix effectively?",
            options = listOf(
                "WHERE graduation_year = 2027 only",
                "WHERE department = 'CSE' AND graduation_year = 2027",
                "WHERE LOWER(department) = 'cse'",
                "WHERE gpa > 8.5"
            ),
            correctIndex = 1,
            explanation = "Composite B+ tree indexes are ordered by their leading columns first, so matching `department` unlocks direct index seeking."
        ),

        // ==================== COMPUTER NETWORKS (10) ====================
        QuizQuestion(
            id = "cn_1",
            topicKey = "cn",
            topicLabel = "Computer Networks",
            subTopic = "TCP Congestion Control",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Flow Control", "RTT Estimation", "AIMD"),
            prompt = "In TCP Slow Start, how does the congestion window (`cwnd`) grow per round-trip time (RTT)?",
            options = listOf(
                "Linearly by 1 MSS per RTT",
                "Exponentially (roughly doubling) until ssthresh is reached",
                "Fixed at 1 MSS permanently",
                "Halves every RTT"
            ),
            correctIndex = 1,
            explanation = "Each acknowledged packet adds 1 MSS to `cwnd`, so it doubles every RTT until crossing `ssthresh`."
        ),
        QuizQuestion(
            id = "cn_2",
            topicKey = "cn",
            topicLabel = "Computer Networks",
            subTopic = "Transport Layer",
            difficulty = "Core",
            prerequisiteSkills = listOf("OSI Model", "Sockets & Ports"),
            prompt = "Which transport protocol is preferred for real-time video calls where minimal latency beats retransmitting lost frames?",
            options = listOf("TCP", "UDP", "ICMP", "FTP"),
            correctIndex = 1,
            explanation = "UDP skips connection handshakes and retransmission stalls, ideal for latency-sensitive live media."
        ),
        QuizQuestion(
            id = "cn_3",
            topicKey = "cn",
            topicLabel = "Computer Networks",
            subTopic = "TCP Handshake",
            difficulty = "Core",
            prerequisiteSkills = listOf("TCP Headers", "Sequence Numbers"),
            prompt = "What is the exact sequence of flags exchanged during a standard TCP three-way handshake?",
            options = listOf(
                "SYN → ACK → FIN",
                "SYN → SYN-ACK → ACK",
                "ACK → SYN → RST",
                "HELLO → OK → READY"
            ),
            correctIndex = 1,
            explanation = "Client sends SYN, server replies SYN-ACK, and client confirms with ACK to synchronize sequence numbers."
        ),
        QuizQuestion(
            id = "cn_4",
            topicKey = "cn",
            topicLabel = "Computer Networks",
            subTopic = "HTTP & REST",
            difficulty = "Core",
            prerequisiteSkills = listOf("Application Layer", "Client-Server Model"),
            prompt = "Which HTTP status code indicates a resource was successfully created as a result of a POST request?",
            options = listOf("200 OK", "201 Created", "304 Not Modified", "403 Forbidden"),
            correctIndex = 1,
            explanation = "201 Created specifically communicates that a new server resource has been generated."
        ),
        QuizQuestion(
            id = "cn_5",
            topicKey = "cn",
            topicLabel = "Computer Networks",
            subTopic = "OSI Model",
            difficulty = "Core",
            prerequisiteSkills = listOf("Layer Responsibilities", "Encapsulation"),
            prompt = "At which OSI layer do routers forward IP packets across different networks?",
            options = listOf("Physical Layer (1)", "Data Link Layer (2)", "Network Layer (3)", "Transport Layer (4)"),
            correctIndex = 2,
            explanation = "Layer 3 (Network) handles logical IP addressing and cross-network routing decisions."
        ),
        QuizQuestion(
            id = "cn_6",
            topicKey = "cn",
            topicLabel = "Computer Networks",
            subTopic = "Subnetting",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Binary Arithmetic", "CIDR Notation"),
            prompt = "How many usable host IPv4 addresses are available inside a /26 subnet?",
            options = listOf("30", "62", "64", "126"),
            correctIndex = 1,
            explanation = "A /26 leaves 6 host bits (2⁶ = 64 total addresses); subtracting the network and broadcast addresses leaves 62 usable hosts."
        ),
        QuizQuestion(
            id = "cn_7",
            topicKey = "cn",
            topicLabel = "Computer Networks",
            subTopic = "DNS",
            difficulty = "Core",
            prerequisiteSkills = listOf("Application Layer", "UDP/TCP Ports"),
            prompt = "What is the primary function of the Domain Name System (DNS)?",
            options = listOf(
                "Encrypt HTTP payloads with TLS",
                "Translate human-readable domain names into IP addresses",
                "Assign dynamic MAC addresses to Ethernet ports",
                "Detect duplicate TCP segments"
            ),
            correctIndex = 1,
            explanation = "DNS acts as the distributed directory mapping names like example.edu to routable IP addresses."
        ),
        QuizQuestion(
            id = "cn_8",
            topicKey = "cn",
            topicLabel = "Computer Networks",
            subTopic = "TCP Reno",
            difficulty = "Hard",
            prerequisiteSkills = listOf("TCP Congestion Control", "Duplicate ACKs"),
            prompt = "In TCP Reno, what event triggers Fast Retransmit before a full retransmission timeout occurs?",
            options = listOf(
                "Receiving 1 out-of-order FIN flag",
                "Receiving 3 duplicate ACKs for the same sequence number",
                "Window size reaching 0 once",
                "TTL expiring at a router"
            ),
            correctIndex = 1,
            explanation = "Three duplicate ACKs signal a likely dropped packet while later packets are still arriving, triggering fast recovery."
        ),
        QuizQuestion(
            id = "cn_9",
            topicKey = "cn",
            topicLabel = "Computer Networks",
            subTopic = "Security & TLS",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Public-Key Crypto", "HTTP Basics"),
            prompt = "Why does HTTPS/TLS combine asymmetric cryptography with symmetric encryption?",
            options = listOf(
                "Symmetric encryption is only supported on mobile phones",
                "Asymmetric crypto safely exchanges session keys; symmetric crypto encrypts bulk traffic quickly",
                "Asymmetric keys are shorter and faster than AES",
                "TLS does not use symmetric encryption"
            ),
            correctIndex = 1,
            explanation = "Hybrid encryption delivers secure key exchange plus high-throughput AES/ChaCha20 bulk encryption."
        ),
        QuizQuestion(
            id = "cn_10",
            topicKey = "cn",
            topicLabel = "Computer Networks",
            subTopic = "Routing Algorithms",
            difficulty = "Medium",
            prerequisiteSkills = listOf("Graph Shortest Paths", "Dijkstra's Algorithm"),
            prompt = "OSPF (Open Shortest Path First) is a link-state routing protocol that computes shortest paths using:",
            options = listOf("Bellman-Ford", "Dijkstra's algorithm", "Bubble Sort", "Flooding without topology"),
            correctIndex = 1,
            explanation = "Each OSPF router builds a complete link-state topology graph and runs Dijkstra's shortest path first algorithm."
        )
    )

    fun questionsForSubject(topicKey: String): List<QuizQuestion> {
        return if (topicKey == "all") {
            val grouped = listOf("dsa", "dp", "os", "ml", "dbms", "cn").map { key ->
                allQuestions.filter { it.topicKey == key }.shuffled()
            }
            val picked = mutableListOf<QuizQuestion>()
            // Take 2 from weakest/core 4 subjects + 1 from remaining 2 = 10 balanced questions
            picked.addAll(grouped[0].take(2)) // dsa
            picked.addAll(grouped[1].take(2)) // dp
            picked.addAll(grouped[2].take(2)) // os
            picked.addAll(grouped[3].take(2)) // ml
            picked.addAll(grouped[4].take(1)) // dbms
            picked.addAll(grouped[5].take(1)) // cn
            picked.shuffled()
        } else {
            allQuestions.filter { it.topicKey == topicKey }.take(10)
        }
    }

    fun subjectTitleFor(topicKey: String): String {
        return subjects.firstOrNull { it.topicKey == topicKey }?.title ?: "Adaptive Quiz"
    }
}
