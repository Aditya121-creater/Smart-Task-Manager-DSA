import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;

/**
 * Smart Task Scheduler
 * DSA concepts: ArrayList, HashMap, HashSet, PriorityQueue (binary heap).
 */
public class Main extends JFrame {
    private static final String DATA_FILE = "tasks.dat";

    private final List<Task> tasks = new ArrayList<>();
    private final Map<Integer, Task> taskIndex = new HashMap<>();
    private final Set<Integer> usedIds = new HashSet<>();
    private PriorityQueue<Task> scheduler = new PriorityQueue<>(TASK_ORDER);
    private int nextId = 1;

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"ID", "Task", "Priority", "Due date", "Status"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable taskTable = new JTable(tableModel);
    private final JTextField searchField = new JTextField(18);
    private final JLabel recommendationLabel = new JLabel("Next task: Add a task to get started.");
    private final JLabel statsLabel = new JLabel("Total: 0     Pending: 0     Completed: 0");

    private static final Map<String, Integer> PRIORITY_VALUE = Map.of(
            "High", 3, "Medium", 2, "Low", 1);

    private static final Comparator<Task> TASK_ORDER =
            Comparator.comparingInt((Task t) -> PRIORITY_VALUE.getOrDefault(t.priority, 0))
                    .reversed()
                    .thenComparing(t -> t.dueDate);

    public Main() {
        super("Smart Task Scheduler");
        loadTasks();
        rebuildIndexes();
        buildInterface();
        refreshView();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(920, 620);
        setMinimumSize(new Dimension(760, 500));
        setLocationRelativeTo(null);
    }

    private void buildInterface() {
        Color navy = new Color(24, 34, 54);
        Color blue = new Color(48, 105, 190);
        Color background = new Color(245, 247, 251);

        JPanel root = new JPanel(new BorderLayout(14, 14));
        root.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        root.setBackground(background);
        setContentPane(root);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Smart Task Scheduler");
        title.setFont(new Font("SansSerif", Font.BOLD, 27));
        title.setForeground(navy);
        JLabel subtitle = new JLabel("Organize work. Prioritize wisely. Get things done.");
        subtitle.setForeground(new Color(100, 110, 125));
        JPanel heading = new JPanel(new GridLayout(2, 1, 0, 4));
        heading.setOpaque(false);
        heading.add(title);
        heading.add(subtitle);
        header.add(heading, BorderLayout.WEST);

        JButton addButton = styledButton("+ Add Task", blue);
        addButton.addActionListener(e -> showTaskDialog(null));
        header.add(addButton, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(10, 12));
        center.setOpaque(false);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        searchField.setToolTipText("Search by task name or description");
        JButton searchButton = styledButton("Search", navy);
        JButton clearButton = styledButton("Clear", new Color(110, 120, 135));
        searchButton.addActionListener(e -> refreshView());
        clearButton.addActionListener(e -> {
            searchField.setText("");
            refreshView();
        });
        toolbar.add(new JLabel("Find task:"));
        toolbar.add(searchField);
        toolbar.add(searchButton);
        toolbar.add(clearButton);
        center.add(toolbar, BorderLayout.NORTH);

        taskTable.setRowHeight(30);
        taskTable.setFont(new Font("SansSerif", Font.PLAIN, 13));
        taskTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
        taskTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        taskTable.setFillsViewportHeight(true);
        taskTable.getColumnModel().getColumn(0).setMaxWidth(55);
        taskTable.getColumnModel().getColumn(2).setMaxWidth(100);
        taskTable.getColumnModel().getColumn(4).setMaxWidth(110);
        JScrollPane scroll = new JScrollPane(taskTable);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(220, 225, 233)));
        center.add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        bottom.setOpaque(false);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        JButton editButton = styledButton("Edit", new Color(83, 97, 120));
        JButton completeButton = styledButton("Mark Complete", new Color(35, 145, 105));
        JButton deleteButton = styledButton("Delete", new Color(190, 75, 75));
        JButton nextButton = styledButton("Recommend Next Task", blue);
        editButton.addActionListener(e -> editSelectedTask());
        completeButton.addActionListener(e -> completeSelectedTask());
        deleteButton.addActionListener(e -> deleteSelectedTask());
        nextButton.addActionListener(e -> showRecommendation());
        actions.add(editButton);
        actions.add(completeButton);
        actions.add(deleteButton);
        actions.add(nextButton);
        bottom.add(actions, BorderLayout.NORTH);

        JPanel info = new JPanel(new GridLayout(2, 1, 0, 6));
        info.setBackground(Color.WHITE);
        info.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(225, 230, 238)),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        recommendationLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        recommendationLabel.setForeground(navy);
        statsLabel.setForeground(new Color(95, 105, 120));
        info.add(recommendationLabel);
        info.add(statsLabel);
        bottom.add(info, BorderLayout.SOUTH);

        center.add(bottom, BorderLayout.SOUTH);
        root.add(center, BorderLayout.CENTER);

        getRootPane().setDefaultButton(addButton);
    }

    private JButton styledButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setFocusPainted(false);
        button.setForeground(Color.WHITE);
        button.setBackground(color);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setBorder(BorderFactory.createEmptyBorder(9, 13, 9, 13));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private void showTaskDialog(Task existing) {
        JTextField titleField = new JTextField(existing == null ? "" : existing.title, 22);
        JTextArea descriptionArea = new JTextArea(existing == null ? "" : existing.description, 3, 22);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        JComboBox<String> priorityBox = new JComboBox<>(new String[]{"High", "Medium", "Low"});
        JTextField dueField = new JTextField(existing == null ? LocalDate.now().plusDays(1).toString() : existing.dueDate, 12);
        if (existing != null) priorityBox.setSelectedItem(existing.priority);

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0; c.gridy = 0; panel.add(new JLabel("Task name:"), c);
        c.gridx = 1; panel.add(titleField, c);
        c.gridx = 0; c.gridy++; panel.add(new JLabel("Description:"), c);
        c.gridx = 1; panel.add(new JScrollPane(descriptionArea), c);
        c.gridx = 0; c.gridy++; panel.add(new JLabel("Priority:"), c);
        c.gridx = 1; panel.add(priorityBox, c);
        c.gridx = 0; c.gridy++; panel.add(new JLabel("Due date (YYYY-MM-DD):"), c);
        c.gridx = 1; panel.add(dueField, c);

        int result = JOptionPane.showConfirmDialog(this, panel,
                existing == null ? "Add New Task" : "Edit Task",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result != JOptionPane.OK_OPTION) return;

        String taskTitle = titleField.getText().trim();
        String dueDate = dueField.getText().trim();
        if (taskTitle.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a task name.", "Missing information", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            LocalDate.parse(dueDate);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Enter the due date in YYYY-MM-DD format.", "Invalid date", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (existing == null) {
            Task task = new Task(nextId++, taskTitle, descriptionArea.getText().trim(),
                    (String) priorityBox.getSelectedItem(), dueDate, false);
            tasks.add(task);
            usedIds.add(task.id);
            taskIndex.put(task.id, task);
        } else {
            existing.title = taskTitle;
            existing.description = descriptionArea.getText().trim();
            existing.priority = (String) priorityBox.getSelectedItem();
            existing.dueDate = dueDate;
        }
        saveTasks();
        refreshView();
    }

    private Task selectedTask() {
        int row = taskTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Please select a task first.", "No task selected", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        int id = (Integer) tableModel.getValueAt(taskTable.convertRowIndexToModel(row), 0);
        return taskIndex.get(id);
    }

    private void editSelectedTask() {
        Task task = selectedTask();
        if (task != null) showTaskDialog(task);
    }

    private void completeSelectedTask() {
        Task task = selectedTask();
        if (task == null) return;
        if (task.completed) {
            JOptionPane.showMessageDialog(this, "This task is already completed.");
            return;
        }
        task.completed = true;
        saveTasks();
        refreshView();
    }

    private void deleteSelectedTask() {
        Task task = selectedTask();
        if (task == null) return;
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete \"" + task.title + "\"?", "Confirm deletion", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            tasks.remove(task);
            taskIndex.remove(task.id);
            usedIds.remove(task.id);
            saveTasks();
            refreshView();
        }
    }

    private void showRecommendation() {
        rebuildScheduler();
        Task next = scheduler.peek();
        if (next == null) {
            JOptionPane.showMessageDialog(this, "There are no pending tasks. Great work!");
            return;
        }
        JOptionPane.showMessageDialog(this,
                "Recommended next task:\n\n" + next.title +
                "\nPriority: " + next.priority +
                "\nDue date: " + next.dueDate,
                "Scheduler Recommendation", JOptionPane.INFORMATION_MESSAGE);
    }

    private void rebuildScheduler() {
        scheduler.clear();
        for (Task task : tasks) {
            if (!task.completed) scheduler.offer(task);
        }
    }

    private void refreshView() {
        tableModel.setRowCount(0);
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        for (Task task : tasks) {
            String searchable = (task.title + " " + task.description).toLowerCase(Locale.ROOT);
            if (query.isEmpty() || searchable.contains(query)) {
                tableModel.addRow(new Object[]{
                        task.id, task.title, task.priority, task.dueDate,
                        task.completed ? "Completed" : "Pending"
                });
            }
        }
        rebuildScheduler();
        long completed = tasks.stream().filter(t -> t.completed).count();
        statsLabel.setText("Total: " + tasks.size() + "     Pending: " +
                (tasks.size() - completed) + "     Completed: " + completed);
        Task next = scheduler.peek();
        recommendationLabel.setText(next == null
                ? "Next task: No pending tasks."
                : "Suggested next: " + next.title + "  |  " + next.priority + " priority  |  Due " + next.dueDate);
    }

    private void rebuildIndexes() {
        taskIndex.clear();
        usedIds.clear();
        int max = 0;
        for (Task task : tasks) {
            taskIndex.put(task.id, task);
            usedIds.add(task.id);
            max = Math.max(max, task.id);
        }
        nextId = max + 1;
    }

    @SuppressWarnings("unchecked")
    private void loadTasks() {
        File file = new File(DATA_FILE);
        if (!file.exists()) return;
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
            Object object = in.readObject();
            if (object instanceof ArrayList<?>) {
                tasks.addAll((ArrayList<Task>) object);
            }
        } catch (IOException | ClassNotFoundException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not load saved tasks. A new task list will be started.\n" + ex.getMessage(),
                    "Load warning", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void saveTasks() {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(DATA_FILE))) {
            out.writeObject(new ArrayList<>(tasks));
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not save tasks:\n" + ex.getMessage(),
                    "Save error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static class Task implements Serializable {
        private static final long serialVersionUID = 1L;
        int id;
        String title;
        String description;
        String priority;
        String dueDate;
        boolean completed;

        Task(int id, String title, String description, String priority, String dueDate, boolean completed) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.priority = priority;
            this.dueDate = dueDate;
            this.completed = completed;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }
}
