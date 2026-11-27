# Smart Task Scheduler (Java)

A one-day DSA college project built with Java Swing.

## Requirements
- JDK 17 or newer
- Visual Studio Code
- VS Code Extension Pack for Java

## Run in VS Code
1. Extract the project folder.
2. Open the `SmartTaskScheduler` folder in VS Code.
3. Open `Main.java`.
4. Click **Run** above the `main` method, or use the integrated terminal:
   ```bash
   javac Main.java
   java Main
   ```
5. The app saves tasks in `tasks.dat` in the working directory.

## Features
- Add, edit, delete and complete tasks
- High, Medium and Low priority
- Due dates
- Search by task title or description
- Next-task recommendation
- Task statistics
- Automatic save/load

## DSA concepts used
- `ArrayList<Task>`: maintains the task collection
- `HashMap<Integer, Task>`: maps task IDs to task objects for direct lookup
- `HashSet<Integer>`: tracks used task IDs
- `PriorityQueue<Task>`: schedules pending tasks using a heap-based priority queue
- `Comparator`: orders High before Medium before Low, then earlier due dates first

## Complexity notes
Let n be the number of tasks.
- Add to ArrayList: amortized O(1)
- HashMap lookup: average O(1)
- HashSet membership: average O(1)
- PriorityQueue insertion/removal: O(log n)
- Finding the recommended task after rebuilding the queue: O(n) to build, O(1) to peek
- Search in the displayed task list: O(n) string checks

## Project explanation
The scheduler gives higher-priority tasks preference. If two tasks have the same priority, the task with the earlier due date is recommended first. Completed tasks are excluded from scheduling.
