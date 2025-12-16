import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

// ===========================
// Бурдж Халифа отель :P
// =================================
public class HotelLab extends JFrame {

    private BookingSystem hotelSystem;
    private JTable roomTable;
    private DefaultTableModel tableModel;
    private JTextArea logArea;
    private JComboBox<String> typeFilterBox;
    private JTextField priceFilterField;
    private JComboBox<String> strategyBox;

    public HotelLab() {
        // 1. Инициализация системы
        hotelSystem = new BookingSystem();
        initHotelData();

        // 2. Настройка окна
        setTitle("Система бронирования отелей (Lab 3)");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // 3. Создание вкладок
        JTabbedPane tabbedPane = new JTabbedPane();

        // --- Вкладка 1: Бронирование ---
        JPanel bookingPanel = new JPanel(new BorderLayout());

        // Верхняя панель (Поиск)
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.setBorder(BorderFactory.createTitledBorder("Поиск номеров"));

        searchPanel.add(new JLabel("Тип:"));
        typeFilterBox = new JComboBox<>(new String[]{"Все", "Standard", "Luxury", "Family"});
        searchPanel.add(typeFilterBox);

        searchPanel.add(new JLabel("Макс. цена:"));
        priceFilterField = new JTextField("15000", 7);
        searchPanel.add(priceFilterField);

        JButton searchButton = new JButton("Найти");
        searchPanel.add(searchButton);
        JButton resetButton = new JButton("Сброс");
        searchPanel.add(resetButton);

        bookingPanel.add(searchPanel, BorderLayout.NORTH);

        // Центр (Таблица)
        String[] columnNames = {"Номер", "Тип", "Цена", "Статус"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override // Запрет редактирования ячеек
            public boolean isCellEditable(int row, int column) { return false; }
        };
        roomTable = new JTable(tableModel);
        roomTable.setRowHeight(25);
        roomTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bookingPanel.add(new JScrollPane(roomTable), BorderLayout.CENTER);

        // Низ (Кнопки бронирования)
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actionPanel.setBorder(BorderFactory.createTitledBorder("Действия"));

        actionPanel.add(new JLabel("Тариф:"));
        strategyBox = new JComboBox<>(new String[]{"Обычный", "VIP (-15%)", "Сезонный (-30%)"});
        actionPanel.add(strategyBox);

        JButton bookButton = new JButton("Забронировать выбранный");
        bookButton.setBackground(new Color(100, 200, 100)); // Зелененькая
        actionPanel.add(bookButton);

        bookingPanel.add(actionPanel, BorderLayout.SOUTH);

        // --- Вкладка 2: Уведомления (Observer) ---
        JPanel logPanel = new JPanel(new BorderLayout());
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        logPanel.add(new JScrollPane(logArea), BorderLayout.CENTER);

        // Добавляем вкладки
        tabbedPane.addTab("Бронирование", bookingPanel);
        tabbedPane.addTab("Журнал уведомлений (Observer)", logPanel);
        add(tabbedPane, BorderLayout.CENTER);

        // 4. Подключение OBSERVER к GUI
        // Теперь уведомления пишутся в текстовое поле во второй вкладке
        hotelSystem.addObserver(message -> logArea.append(message + "\n"));

        // 5. Логика кнопок
        updateTable(hotelSystem.getAllRooms()); // Показать все сразу

        searchButton.addActionListener(e -> performSearch());
        resetButton.addActionListener(e -> {
            updateTable(hotelSystem.getAllRooms());
            typeFilterBox.setSelectedIndex(0);
            priceFilterField.setText("15000");
        });

        bookButton.addActionListener(e -> performBooking());
    }

    private void initHotelData() {
        // Factory Method в действии
        hotelSystem.addRoom(RoomFactory.createRoom("Standard", 101));
        hotelSystem.addRoom(RoomFactory.createRoom("Standard", 102));
        hotelSystem.addRoom(RoomFactory.createRoom("Standard", 103));
        hotelSystem.addRoom(RoomFactory.createRoom("Luxury", 201));
        hotelSystem.addRoom(RoomFactory.createRoom("Luxury", 202));
        hotelSystem.addRoom(RoomFactory.createRoom("Family", 301));
        hotelSystem.addRoom(RoomFactory.createRoom("Family", 302));
    }

    private void performSearch() {
        try {
            String type = (String) typeFilterBox.getSelectedItem();
            double maxPrice = Double.parseDouble(priceFilterField.getText());
            List<Room> results;

            if (type.equals("Все")) {
                results = hotelSystem.getAllRooms().stream()
                        .filter(r -> r.getBasePrice() <= maxPrice)
                        .collect(Collectors.toList());
            } else {
                results = hotelSystem.searchRooms(type, maxPrice);
            }
            updateTable(results);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Введите корректную цену!");
        }
    }

    private void performBooking() {
        int selectedRow = roomTable.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Выберите номер из списка!");
            return;
        }

        int roomNum = (int) tableModel.getValueAt(selectedRow, 0);

        // Выбор стратегии
        PricingStrategy strategy;
        String strategyName = (String) strategyBox.getSelectedItem();
        if (strategyName.contains("VIP")) strategy = new VipDiscountStrategy();
        else if (strategyName.contains("Сезонный")) strategy = new SeasonalDiscountStrategy();
        else strategy = new FullPriceStrategy();

        // Попытка бронирования
        boolean success = hotelSystem.bookRoom(roomNum, strategy);

        if (success) {
            JOptionPane.showMessageDialog(this, "Номер " + roomNum + " успешно забронирован!");
            updateTable(hotelSystem.getAllRooms()); // Обновить таблицу
        } else {
            JOptionPane.showMessageDialog(this, "Ошибка: номер уже занят.", "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateTable(List<Room> rooms) {
        tableModel.setRowCount(0); // Очистка
        for (Room r : rooms) {
            tableModel.addRow(new Object[]{
                    r.getNumber(),
                    r.getType(),
                    r.getBasePrice(),
                    r.isAvailable() ? "Свободен" : "ЗАНЯТ"
            });
        }
    }

    public static void main(String[] args) {
        // Установка стиля окна под операционную систему
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new HotelLab().setVisible(true));
    }
}

// ==========================================
// 2. МОДЕЛИ И FACTORY
// ==========================================
abstract class Room {
    protected int number;
    protected double basePrice;
    protected boolean isAvailable = true;

    public Room(int number, double basePrice) {
        this.number = number;
        this.basePrice = basePrice;
    }
    public void setAvailable(boolean available) { isAvailable = available; }
    public boolean isAvailable() { return isAvailable; }
    public double getBasePrice() { return basePrice; }
    public int getNumber() { return number; }
    public abstract String getType();
}

class StandardRoom extends Room {
    public StandardRoom(int number) { super(number, 3000.0); }
    @Override public String getType() { return "Standard"; }
}
class LuxuryRoom extends Room {
    public LuxuryRoom(int number) { super(number, 10000.0); }
    @Override public String getType() { return "Luxury"; }
}
class FamilyRoom extends Room {
    public FamilyRoom(int number) { super(number, 6000.0); }
    @Override public String getType() { return "Family"; }
}

class RoomFactory {
    public static Room createRoom(String type, int number) {
        switch (type.toLowerCase()) {
            case "standard": return new StandardRoom(number);
            case "luxury": return new LuxuryRoom(number);
            case "family": return new FamilyRoom(number);
            default: throw new IllegalArgumentException("Unknown type");
        }
    }
}

// ==========================================
// 3. STRATEGY (Скидки)
// ==========================================
interface PricingStrategy {
    double calculatePrice(double basePrice);
}
class FullPriceStrategy implements PricingStrategy {
    @Override public double calculatePrice(double basePrice) { return basePrice; }
}
class VipDiscountStrategy implements PricingStrategy {
    @Override public double calculatePrice(double basePrice) { return basePrice * 0.85; }
}
class SeasonalDiscountStrategy implements PricingStrategy {
    @Override public double calculatePrice(double basePrice) { return basePrice * 0.70; }
}

// ==========================================
// 4. OBSERVER (Уведомления)
// ==========================================
interface Observer {
    void update(String message);
}
// Мы используем лямбду в GUI, но интерфейс обязан быть

// ==========================================
// 5. BOOKING SYSTEM (Менеджер)
// ==========================================
class BookingSystem {
    private List<Room> rooms = new ArrayList<>();
    private List<Observer> observers = new ArrayList<>();

    public void addRoom(Room room) { rooms.add(room); }
    public List<Room> getAllRooms() { return rooms; }

    public void addObserver(Observer o) { observers.add(o); }

    private void notifyObservers(String message) {
        for (Observer o : observers) o.update(message);
    }

    public List<Room> searchRooms(String type, double maxPrice) {
        return rooms.stream()
                .filter(r -> r.getType().equalsIgnoreCase(type))
                .filter(r -> r.getBasePrice() <= maxPrice)
                .collect(Collectors.toList());
    }

    public boolean bookRoom(int roomNumber, PricingStrategy strategy) {
        Room room = rooms.stream().filter(r -> r.getNumber() == roomNumber).findFirst().orElse(null);

        if (room == null || !room.isAvailable()) return false;

        room.setAvailable(false);
        double finalPrice = strategy.calculatePrice(room.getBasePrice());

        // Формируем разные типы уведомлений
        String logMsg = String.format("[LOG] Номер %d забронирован. Итог: %.2f", roomNumber, finalPrice);
        String emailMsg = String.format("[EMAIL] Подтверждение брони %d отправлено клиенту.", roomNumber);
        String smsMsg = String.format("[SMS] Списание средств %.2f за номер %d.", finalPrice, roomNumber);

        notifyObservers(logMsg);
        notifyObservers(emailMsg);
        notifyObservers(smsMsg);
        notifyObservers("------------------------------------------------");

        return true;
    }
}