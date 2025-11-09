import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class MedicineStockManagement extends JFrame implements ActionListener {

    // --- DB CONNECTION DETAILS ---
    private static final String DB_URL = "jdbc:mysql://localhost:3306/pharmacy_db";
    private static final String DB_USER = "root";      // <-- your MySQL username
    private static final String DB_PASS = "";          // <-- your MySQL password

    // --- COMPONENTS ---
    private JTextField nameField, batchField, expiryField, quantityField, priceField, searchField;
    private JButton addBtn, updateBtn, deleteBtn, searchBtn, clearBtn, refreshBtn;
    private JTable table;
    private DefaultTableModel model;

    public MedicineStockManagement() {
        setTitle("💊 Medicine Stock Management System");
        setSize(850, 550);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // ---------- TITLE ----------
        JLabel title = new JLabel("Medicine Stock Management System", JLabel.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        add(title, BorderLayout.NORTH);

        // ---------- FORM PANEL ----------
        JPanel form = new JPanel(new GridLayout(6, 2, 10, 10));
        form.setBorder(BorderFactory.createTitledBorder("Medicine Details"));

        nameField = new JTextField();
        batchField = new JTextField();
        expiryField = new JTextField("YYYY-MM-DD");
        quantityField = new JTextField();
        priceField = new JTextField();

        form.add(new JLabel("Medicine Name:"));
        form.add(nameField);
        form.add(new JLabel("Batch No:"));
        form.add(batchField);
        form.add(new JLabel("Expiry Date:"));
        form.add(expiryField);
        form.add(new JLabel("Quantity:"));
        form.add(quantityField);
        form.add(new JLabel("Price per Unit:"));
        form.add(priceField);

        addBtn = new JButton("Add");
        updateBtn = new JButton("Update");
        deleteBtn = new JButton("Delete");
        clearBtn = new JButton("Clear");
        refreshBtn = new JButton("Refresh");

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(addBtn);
        buttonPanel.add(updateBtn);
        buttonPanel.add(deleteBtn);
        buttonPanel.add(clearBtn);
        buttonPanel.add(refreshBtn);

        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.add(form, BorderLayout.CENTER);
        leftPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(leftPanel, BorderLayout.WEST);

        // ---------- TABLE PANEL ----------
        model = new DefaultTableModel(new String[]{"ID", "Name", "Batch", "Expiry Date", "Qty", "Price"}, 0);
        table = new JTable(model);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createTitledBorder("Medicine Stock"));
        add(scroll, BorderLayout.CENTER);

        // ---------- SEARCH PANEL ----------
        JPanel searchPanel = new JPanel();
        searchPanel.add(new JLabel("Search by Name:"));
        searchField = new JTextField(15);
        searchBtn = new JButton("Search");
        searchPanel.add(searchField);
        searchPanel.add(searchBtn);
        add(searchPanel, BorderLayout.SOUTH);

        // ---------- ACTION LISTENERS ----------
        addBtn.addActionListener(this);
        updateBtn.addActionListener(this);
        deleteBtn.addActionListener(this);
        clearBtn.addActionListener(this);
        refreshBtn.addActionListener(this);
        searchBtn.addActionListener(this);

        // ---------- INITIAL LOAD ----------
        loadTableData();
    }

    // ---------- LOAD TABLE ----------
    private void loadTableData() {
        try (Connection con = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            model.setRowCount(0); // Clear table
            Statement st = con.createStatement();
            ResultSet rs = st.executeQuery("SELECT * FROM medicines");

            while (rs.next()) {
                int id = rs.getInt("id");
                String name = rs.getString("name");
                String batch = rs.getString("batch_no");
                String expiry = rs.getString("expiry_date");
                int qty = rs.getInt("quantity");
                double price = rs.getDouble("price");

                // Check expiry or low stock
                LocalDate exp = LocalDate.parse(expiry);
                boolean expired = exp.isBefore(LocalDate.now());
                boolean lowStock = qty < 10;

                model.addRow(new Object[]{id, name, batch, expiry, qty, price});

                if (expired) {
                    JOptionPane.showMessageDialog(this, "⚠️ " + name + " (Batch " + batch + ") is expired!");
                } else if (lowStock) {
                    JOptionPane.showMessageDialog(this, "⚠️ Low stock alert for: " + name);
                }
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error loading data: " + e.getMessage());
        }
    }

    // ---------- ADD MEDICINE ----------
    private void addMedicine() {
        try (Connection con = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            String name = nameField.getText();
            String batch = batchField.getText();
            LocalDate expiry = LocalDate.parse(expiryField.getText());
            int qty = Integer.parseInt(quantityField.getText());
            double price = Double.parseDouble(priceField.getText());

            String sql = "INSERT INTO medicines(name, batch_no, expiry_date, quantity, price) VALUES(?,?,?,?,?)";
            PreparedStatement ps = con.prepareStatement(sql);
            ps.setString(1, name);
            ps.setString(2, batch);
            ps.setDate(3, Date.valueOf(expiry));
            ps.setInt(4, qty);
            ps.setDouble(5, price);
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "✅ Medicine added successfully!");
            loadTableData();
            clearFields();

        } catch (DateTimeParseException e) {
            JOptionPane.showMessageDialog(this, "Enter valid date (YYYY-MM-DD)!");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error adding medicine: " + e.getMessage());
        }
    }

    // ---------- UPDATE MEDICINE ----------
    private void updateMedicine() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Select a medicine to update!");
            return;
        }

        int id = (int) model.getValueAt(row, 0);

        try (Connection con = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            String sql = "UPDATE medicines SET name=?, batch_no=?, expiry_date=?, quantity=?, price=? WHERE id=?";
            PreparedStatement ps = con.prepareStatement(sql);
            ps.setString(1, nameField.getText());
            ps.setString(2, batchField.getText());
            ps.setDate(3, Date.valueOf(LocalDate.parse(expiryField.getText())));
            ps.setInt(4, Integer.parseInt(quantityField.getText()));
            ps.setDouble(5, Double.parseDouble(priceField.getText()));
            ps.setInt(6, id);
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "✅ Medicine updated successfully!");
            loadTableData();
            clearFields();

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error updating: " + e.getMessage());
        }
    }

    // ---------- DELETE MEDICINE ----------
    private void deleteMedicine() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Select a medicine to delete!");
            return;
        }
        int id = (int) model.getValueAt(row, 0);

        try (Connection con = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            PreparedStatement ps = con.prepareStatement("DELETE FROM medicines WHERE id=?");
            ps.setInt(1, id);
            ps.executeUpdate();

            JOptionPane.showMessageDialog(this, "🗑️ Medicine deleted!");
            loadTableData();

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error deleting: " + e.getMessage());
        }
    }

    // ---------- SEARCH ----------
    private void searchMedicine() {
        String keyword = searchField.getText();
        try (Connection con = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {
            model.setRowCount(0);
            PreparedStatement ps = con.prepareStatement("SELECT * FROM medicines WHERE name LIKE ?");
            ps.setString(1, "%" + keyword + "%");
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                model.addRow(new Object[]{
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getString("batch_no"),
                        rs.getString("expiry_date"),
                        rs.getInt("quantity"),
                        rs.getDouble("price")
                });
            }

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error searching: " + e.getMessage());
        }
    }

    // ---------- CLEAR ----------
    private void clearFields() {
        nameField.setText("");
        batchField.setText("");
        expiryField.setText("YYYY-MM-DD");
        quantityField.setText("");
        priceField.setText("");
    }

    // ---------- ACTION HANDLER ----------
    @Override
    public void actionPerformed(ActionEvent e) {
        Object src = e.getSource();
        if (src == addBtn) addMedicine();
        else if (src == updateBtn) updateMedicine();
        else if (src == deleteBtn) deleteMedicine();
        else if (src == clearBtn) clearFields();
        else if (src == refreshBtn) loadTableData();
        else if (src == searchBtn) searchMedicine();
    }

    // ---------- MAIN ----------
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new MedicineStockManagement().setVisible(true);
        });
    }
}
