/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.sql.*;
import java.sql.PreparedStatement;
import java.text.SimpleDateFormat;

/**
 *
 * @author syamn
 */
public class databarang extends javax.swing.JFrame {
    
    private static final java.util.logging.Logger logger = java.util.logging.Logger.getLogger(databarang.class.getName());

    /**
     * Creates new form databarang
     */
    public databarang() {
        initComponents();
        
    DefaultTableModel modelDariTabel = (DefaultTableModel) jTable2.getModel();
    
    DataKeTable dkt = new DataKeTable();
    // Kirim model tersebut agar bisa diisi data oleh class dkt
    dkt.tampilkanData(modelDariTabel);
    
   dkt.isiComboBarang(formpilihbarang); 
    
    // 2. Mengisi Tabel Riwayat Transaksi (jTable1)
    DefaultTableModel modelRiwayat = (DefaultTableModel) jTable1.getModel();
    dkt.riwayattransaksi(modelRiwayat);
    
    
    }
    
    
    
    
    
    
    
    
    
//    menampilkan data ke dalam tabel
    public class DataKeTable {
    // Komponen UI
    private JTable table;
    private DefaultTableModel model;
    
    
    
    
    
    
    
    
    public void tampilkanLaporan(String periode, javax.swing.JLabel lblKeluar, javax.swing.JLabel lblMasuk, javax.swing.JTextArea topbarang) {
    String filterTanggal = "";
    
    // Menentukan filter SQL berdasarkan pilihan ComboBox
    switch (periode) {
        case "Hari ini":
            filterTanggal = "WHERE tanggal = CURDATE()";
            break;
        case "Minggu ini":
            filterTanggal = "WHERE WEEK(tanggal) = WEEK(CURDATE()) AND YEAR(tanggal) = YEAR(CURDATE())";
            break;
        case "Bulan ini":
            filterTanggal = "WHERE MONTH(tanggal) = MONTH(CURDATE()) AND YEAR(tanggal) = YEAR(CURDATE())";
            break;
         case "Tahun ini":
        // Filter untuk mengambil semua data di tahun yang sama dengan tahun sekarang
            filterTanggal = "WHERE YEAR(tanggal) = YEAR(CURDATE())";
            break;
        default:
            filterTanggal = ""; // Semua periode
    }

    try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/test_db", "root", "root")) {
        // 1. Hitung Total Barang Masuk & Keluar
        String sqlStatistik = "SELECT jenis_transaksi, SUM(jumlah) as total FROM transaksi " + filterTanggal + " GROUP BY jenis_transaksi";
        
        lblMasuk.setText("0 unit");
        lblKeluar.setText("0 unit");
        
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sqlStatistik)) {
            while (rs.next()) {
                String jenis = rs.getString("jenis_transaksi");
                int total = rs.getInt("total");
                if (jenis.equals("Barang Masuk")) lblMasuk.setText(total + " unit");
                else if (jenis.equals("Barang Keluar")) lblKeluar.setText(total + " unit");
            }
        }

        // 2. Cari Top 3 Barang Paling Sering Keluar
        String sqlTop3 = "SELECT nama_barang, SUM(jumlah) as total_keluar FROM transaksi " +
                         filterTanggal + " AND jenis_transaksi = 'Barang Keluar' " +
                         "GROUP BY nama_barang ORDER BY total_keluar DESC LIMIT 3";
        
        topbarang.setText("");
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sqlTop3)) {
            int ranking = 1;
            while (rs.next()) {
                topbarang.append(ranking + ". " + rs.getString("nama_barang") + " (" + rs.getInt("total_keluar") + " unit)\n");
                ranking++;
            }
            if (ranking == 1) topbarang.setText("Tidak ada data transaksi.");
        }

    } catch (SQLException e) {
        System.out.println("Gagal memuat laporan: " + e.getMessage());
    }
}
    
    // Fungsi A: Mengisi JComboBox dengan Nama Barang dari database
    // Fungsi untuk memuat daftar barang ke ComboBox
    
    
    
    
    
   public void riwayattransaksi(DefaultTableModel model) {
    model.setRowCount(0);
    // Mengambil data dari tabel transaksi urut berdasarkan ID terbaru
    String sql = "SELECT tanggal, kode_barang, nama_barang, jenis_transaksi, jumlah, keterangan FROM transaksi ORDER BY id_transaksi DESC";
    
    try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/test_db", "root", "root");
         Statement stmt = conn.createStatement();
         ResultSet rs = stmt.executeQuery(sql)) {
         
        while (rs.next()) {
            model.addRow(new Object[]{
                rs.getString("tanggal"),
                rs.getString("kode_barang"),
                rs.getString("nama_barang"),
                rs.getString("jenis_transaksi"),
                rs.getInt("jumlah"),
                rs.getString("keterangan")
            });
        }
    } catch (SQLException e) {
        System.out.println("Gagal memuat riwayat: " + e.getMessage());
    }
}
    public void isiComboBarang(javax.swing.JComboBox combo) {
    combo.removeAllItems();
    combo.addItem("-- Pilih Barang --");
    try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/test_db", "root", "root");
         Statement stmt = conn.createStatement();
         ResultSet rs = stmt.executeQuery("SELECT nama_barang FROM barang")) {
        while (rs.next()) {
            combo.addItem(rs.getString("nama_barang"));
        }
    } catch (SQLException e) {
        System.out.println("Error load combo: " + e.getMessage());
    }
}

// Fungsi utama Transaksi (Save Riwayat + Update Stok)
    public void simpanTransaksi(String namaBarang, String jenis, int jml, String tgl, String ket) {
    // Query INSERT menyertakan kode_barang menggunakan subquery dari tabel barang
    String sqlInsert = "INSERT INTO transaksi (tanggal, kode_barang, nama_barang, jenis_transaksi, jumlah, keterangan) " +
                       "VALUES (?, (SELECT kode_barang FROM barang WHERE nama_barang = ?), ?, ?, ?, ?)";
    
    // Logika pembaruan stok: bertambah (+) untuk Barang Masuk, berkurang (-) untuk Barang Keluar
    String operator = jenis.equals("Barang Masuk") ? "+" : "-";
    String sqlUpdateStok = "UPDATE barang SET jumlah_stok = jumlah_stok " + operator + " ? WHERE nama_barang = ?";

    try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/test_db", "root", "root")) {
        conn.setAutoCommit(false); // Memulai transaksi database

        // 1. Simpan ke tabel transaksi
        try (PreparedStatement psIn = conn.prepareStatement(sqlInsert)) {
            psIn.setString(1, tgl);
            psIn.setString(2, namaBarang); // Pencarian kode_barang via subquery
            psIn.setString(3, namaBarang);
            psIn.setString(4, jenis);
            psIn.setInt(5, jml);
            psIn.setString(6, ket);
            psIn.executeUpdate();
        }

        // 2. Update Stok di tabel barang
        try (PreparedStatement psUp = conn.prepareStatement(sqlUpdateStok)) {
            psUp.setInt(1, jml);
            psUp.setString(2, namaBarang);
            psUp.executeUpdate();
        }

        conn.commit(); // Simpan perubahan secara permanen
        JOptionPane.showMessageDialog(null, "Transaksi Berhasil Disimpan!");
        
    } catch (SQLException e) {
        JOptionPane.showMessageDialog(null, "Gagal: " + e.getMessage());
    }
}

    public void tampilkanData(DefaultTableModel model) {
        // 1. Definisikan Header Kolom
       
        model.setRowCount(0);

        // 2. Query SQL
        String sql = "SELECT * FROM barang"; 
        String url = "jdbc:mysql://localhost:3306/test_db";
        String user = "root";
        String password = "root";

        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/test_db", "root", "root");
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            // 3. Iterasi Data dari Database
            while (rs.next()) {
                Object[] row = {
                    rs.getString("kode_barang"),
                    rs.getString("nama_barang"),
                    rs.getInt("jumlah_stok"),
                    rs.getBigDecimal("harga_satuan")
                };
                // Tambahkan baris ke model tabel
                model.addRow(row);
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Gagal mengambil data: " + e.getMessage());
        }
    }
    
    
    public void tambahData(String kode, String nama, int stok, java.math.BigDecimal harga) {
    String sql = "INSERT INTO barang (kode_barang, nama_barang, jumlah_stok, harga_satuan) VALUES (?, ?, ?, ?)";
    
    // Pastikan URL, User, dan Password sesuai dengan koneksi Anda sebelumnya
    try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/test_db", "root", "root");
         PreparedStatement pstmt = conn.prepareStatement(sql)) {

        // Mengisi parameter tanda tanya (?)
        pstmt.setString(1, kode);
        pstmt.setString(2, nama);
        pstmt.setInt(3, stok);
        pstmt.setBigDecimal(4, harga);

        pstmt.executeUpdate(); // Menjalankan perintah insert ke database
        JOptionPane.showMessageDialog(null, "Data Berhasil Disimpan!");

    } catch (SQLException e) {
        JOptionPane.showMessageDialog(null, "Gagal Simpan ke Database: " + e.getMessage());
    }
}
    
    public void hapusData(String kode) {
    // SQL DELETE berdasarkan Primary Key (kode_barang)
    String sql = "DELETE FROM barang WHERE kode_barang = ?";
    String url = "jdbc:mysql://localhost:3306/test_db";

    try (Connection conn = DriverManager.getConnection(url, "root", "root");
         PreparedStatement pstmt = conn.prepareStatement(sql)) {

        pstmt.setString(1, kode);
        int rowsAffected = pstmt.executeUpdate();

        if (rowsAffected > 0) {
            javax.swing.JOptionPane.showMessageDialog(null, "Data " + kode + " Berhasil Dihapus!");
        } else {
            javax.swing.JOptionPane.showMessageDialog(null, "Kode tidak ditemukan di database.");
        }

    } catch (SQLException e) {
        javax.swing.JOptionPane.showMessageDialog(null, "Error Database: " + e.getMessage());
    }
}

    public void updateData(String kode, String nama, int stok, java.math.BigDecimal harga) {
    // SQL untuk memperbarui data berdasarkan kode_barang
    String sql = "UPDATE barang SET nama_barang=?, jumlah_stok=?, harga_satuan=? WHERE kode_barang=?";
    String url = "jdbc:mysql://localhost:3306/test_db";

    try (Connection conn = DriverManager.getConnection(url, "root", "root");
         PreparedStatement pstmt = conn.prepareStatement(sql)) {

        // Mengisi parameter tanda tanya (?)
       
        pstmt.setString(1, nama);
        pstmt.setInt(2, stok);
        pstmt.setBigDecimal(3, harga);
        pstmt.setString(4, kode); // Kode sebagai kunci pencarian

        int check = pstmt.executeUpdate();
        
        if (check > 0) {
            JOptionPane.showMessageDialog(null, "Data Berhasil Diperbarui!");
        } else {
            JOptionPane.showMessageDialog(null, "Data Gagal Diperbarui (Kode tidak ditemukan)");
        }

    } catch (SQLException e) {
        JOptionPane.showMessageDialog(null, "Error Database: " + e.getMessage());
    }
}
    
}
    
   

    
    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jMenuItem1 = new javax.swing.JMenuItem();
        jPanel1 = new javax.swing.JPanel();
        jLabel1 = new javax.swing.JLabel();
        jTabbedPane1 = new javax.swing.JTabbedPane();
        jPanel3 = new javax.swing.JPanel();
        jPanel7 = new javax.swing.JPanel();
        jLabel8 = new javax.swing.JLabel();
        jLabel9 = new javax.swing.JLabel();
        formkodebarang = new javax.swing.JTextField();
        jLabel10 = new javax.swing.JLabel();
        jLabel11 = new javax.swing.JLabel();
        jLabel12 = new javax.swing.JLabel();
        jButton5 = new javax.swing.JButton();
        jButton6 = new javax.swing.JButton();
        jButton7 = new javax.swing.JButton();
        jButton8 = new javax.swing.JButton();
        formnamabarang = new javax.swing.JTextField();
        formjumlahstok = new javax.swing.JTextField();
        formhargasatuan = new javax.swing.JTextField();
        jPanel9 = new javax.swing.JPanel();
        jLabel13 = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        jTable2 = new javax.swing.JTable();
        jPanel10 = new javax.swing.JPanel();
        jPanel2 = new javax.swing.JPanel();
        jPanel5 = new javax.swing.JPanel();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jLabel4 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        formjumlah = new javax.swing.JTextField();
        jLabel6 = new javax.swing.JLabel();
        simpantransaksi = new javax.swing.JButton();
        formjenistransaksi = new javax.swing.JComboBox<>();
        formpilihbarang = new javax.swing.JComboBox<>();
        jLabel14 = new javax.swing.JLabel();
        formketerangan = new javax.swing.JTextField();
        formtanggal = new com.toedter.calendar.JDateChooser();
        jPanel6 = new javax.swing.JPanel();
        jLabel7 = new javax.swing.JLabel();
        riwayattransaksi = new javax.swing.JScrollPane();
        jTable1 = new javax.swing.JTable();
        jPanel8 = new javax.swing.JPanel();
        jPanel4 = new javax.swing.JPanel();
        jPanel11 = new javax.swing.JPanel();
        jLabel15 = new javax.swing.JLabel();
        jLabel16 = new javax.swing.JLabel();
        periode = new javax.swing.JComboBox<>();
        jPanel12 = new javax.swing.JPanel();
        jLabel17 = new javax.swing.JLabel();
        totalbarangkeluar = new javax.swing.JLabel();
        jPanel15 = new javax.swing.JPanel();
        jLabel18 = new javax.swing.JLabel();
        totalbarangmasuk = new javax.swing.JLabel();
        jPanel17 = new javax.swing.JPanel();
        topbarang_txt = new javax.swing.JLabel();
        jScrollPane1 = new javax.swing.JScrollPane();
        topbarang = new javax.swing.JTextArea();
        jPanel16 = new javax.swing.JPanel();

        jMenuItem1.setText("jMenuItem1");

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setBackground(new java.awt.Color(255, 255, 255));

        jPanel1.setBackground(new java.awt.Color(0, 0, 102));

        jLabel1.setFont(new java.awt.Font("Segoe UI Variable", 1, 23)); // NOI18N
        jLabel1.setForeground(new java.awt.Color(255, 255, 255));
        jLabel1.setText("SISTEM MANAJEMEN INVENTARIS BARANG ");

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel1Layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jLabel1)
                .addGap(160, 160, 160))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(jLabel1)
                .addContainerGap(23, Short.MAX_VALUE))
        );

        jTabbedPane1.setBackground(new java.awt.Color(0, 36, 69));
        jTabbedPane1.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jTabbedPane1.setForeground(new java.awt.Color(255, 255, 255));
        jTabbedPane1.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        jPanel3.setBackground(new java.awt.Color(0, 31, 69));

        jPanel7.setBackground(new java.awt.Color(0, 88, 89));
        jPanel7.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jPanel7.setForeground(new java.awt.Color(255, 255, 255));

        jLabel8.setFont(new java.awt.Font("Segoe UI Semibold", 0, 15)); // NOI18N
        jLabel8.setForeground(new java.awt.Color(255, 255, 255));
        jLabel8.setText("Form Input Data Barang");

        jLabel9.setFont(new java.awt.Font("Segoe UI Semibold", 0, 12)); // NOI18N
        jLabel9.setForeground(new java.awt.Color(255, 255, 255));
        jLabel9.setText("Kode Barang :");

        formkodebarang.setDisabledTextColor(new java.awt.Color(0, 102, 204));
        formkodebarang.addActionListener(this::formkodebarangActionPerformed);

        jLabel10.setFont(new java.awt.Font("Segoe UI Semibold", 0, 12)); // NOI18N
        jLabel10.setForeground(new java.awt.Color(255, 255, 255));
        jLabel10.setText("Nama Barang :");

        jLabel11.setFont(new java.awt.Font("Segoe UI Semibold", 0, 12)); // NOI18N
        jLabel11.setForeground(new java.awt.Color(255, 255, 255));
        jLabel11.setText("Jumlah Stok :");

        jLabel12.setFont(new java.awt.Font("Segoe UI Semibold", 0, 12)); // NOI18N
        jLabel12.setForeground(new java.awt.Color(255, 255, 255));
        jLabel12.setText("Harga Satuan :");

        jButton5.setBackground(new java.awt.Color(0, 204, 0));
        jButton5.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jButton5.setForeground(new java.awt.Color(255, 255, 255));
        jButton5.setText("Tambah");
        jButton5.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jButton5.addActionListener(this::jButton5ActionPerformed);

        jButton6.setBackground(new java.awt.Color(0, 153, 255));
        jButton6.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jButton6.setForeground(new java.awt.Color(255, 255, 255));
        jButton6.setText("Update");
        jButton6.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jButton6.addActionListener(this::jButton6ActionPerformed);

        jButton7.setBackground(new java.awt.Color(255, 0, 0));
        jButton7.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jButton7.setForeground(new java.awt.Color(255, 255, 255));
        jButton7.setText("Hapus");
        jButton7.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jButton7.addActionListener(this::jButton7ActionPerformed);

        jButton8.setBackground(new java.awt.Color(153, 153, 153));
        jButton8.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        jButton8.setForeground(new java.awt.Color(255, 255, 255));
        jButton8.setText("Bersih");
        jButton8.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));
        jButton8.addActionListener(this::jButton8ActionPerformed);

        formnamabarang.setDisabledTextColor(new java.awt.Color(0, 102, 204));
        formnamabarang.addActionListener(this::formnamabarangActionPerformed);

        formjumlahstok.setDisabledTextColor(new java.awt.Color(0, 102, 204));
        formjumlahstok.addActionListener(this::formjumlahstokActionPerformed);

        formhargasatuan.setDisabledTextColor(new java.awt.Color(0, 102, 204));
        formhargasatuan.addActionListener(this::formhargasatuanActionPerformed);

        javax.swing.GroupLayout jPanel7Layout = new javax.swing.GroupLayout(jPanel7);
        jPanel7.setLayout(jPanel7Layout);
        jPanel7Layout.setHorizontalGroup(
            jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel7Layout.createSequentialGroup()
                .addGroup(jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel7Layout.createSequentialGroup()
                        .addGap(14, 14, 14)
                        .addGroup(jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel9)
                            .addComponent(formkodebarang, javax.swing.GroupLayout.PREFERRED_SIZE, 239, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel10, javax.swing.GroupLayout.PREFERRED_SIZE, 113, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel11, javax.swing.GroupLayout.PREFERRED_SIZE, 113, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel12, javax.swing.GroupLayout.PREFERRED_SIZE, 113, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(formnamabarang, javax.swing.GroupLayout.PREFERRED_SIZE, 239, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(formjumlahstok, javax.swing.GroupLayout.PREFERRED_SIZE, 239, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(formhargasatuan, javax.swing.GroupLayout.PREFERRED_SIZE, 239, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(jPanel7Layout.createSequentialGroup()
                        .addGap(23, 23, 23)
                        .addGroup(jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(jPanel7Layout.createSequentialGroup()
                                .addComponent(jButton7, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(18, 18, 18)
                                .addComponent(jButton8, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel7Layout.createSequentialGroup()
                                .addComponent(jButton5, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(18, 18, 18)
                                .addComponent(jButton6, javax.swing.GroupLayout.PREFERRED_SIZE, 100, javax.swing.GroupLayout.PREFERRED_SIZE))))
                    .addGroup(jPanel7Layout.createSequentialGroup()
                        .addGap(50, 50, 50)
                        .addComponent(jLabel8)))
                .addContainerGap(21, Short.MAX_VALUE))
        );
        jPanel7Layout.setVerticalGroup(
            jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel7Layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(jLabel8)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel9)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(formkodebarang, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel10)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(formnamabarang, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel11)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(formjumlahstok, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel12)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(formhargasatuan, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addGroup(jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jButton5, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jButton6, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(jPanel7Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jButton7, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jButton8, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(17, Short.MAX_VALUE))
        );

        jPanel9.setBackground(new java.awt.Color(0, 86, 86));
        jPanel9.setBorder(javax.swing.BorderFactory.createBevelBorder(javax.swing.border.BevelBorder.RAISED));

        jLabel13.setFont(new java.awt.Font("Segoe UI Semibold", 0, 15)); // NOI18N
        jLabel13.setForeground(new java.awt.Color(255, 255, 255));
        jLabel13.setText("Daftar Data Barang");

        jScrollPane2.setBackground(new java.awt.Color(255, 255, 255));
        jScrollPane2.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(153, 153, 153), 2));
        jScrollPane2.setForeground(new java.awt.Color(255, 255, 255));
        jScrollPane2.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jScrollPane2MouseClicked(evt);
            }
        });

        jTable2.setBackground(new java.awt.Color(204, 204, 204));
        jTable2.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Kode Barang", "Nama Barang", "Stok", "Harga Satuan"
            }
        ));
        jTable2.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                jTable2MouseClicked(evt);
            }
        });
        jScrollPane2.setViewportView(jTable2);

        javax.swing.GroupLayout jPanel9Layout = new javax.swing.GroupLayout(jPanel9);
        jPanel9.setLayout(jPanel9Layout);
        jPanel9Layout.setHorizontalGroup(
            jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel9Layout.createSequentialGroup()
                .addGroup(jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel9Layout.createSequentialGroup()
                        .addGap(15, 15, 15)
                        .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 665, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel9Layout.createSequentialGroup()
                        .addGap(29, 29, 29)
                        .addComponent(jLabel13, javax.swing.GroupLayout.PREFERRED_SIZE, 146, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel9Layout.setVerticalGroup(
            jPanel9Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel9Layout.createSequentialGroup()
                .addGap(11, 11, 11)
                .addComponent(jLabel13)
                .addGap(18, 18, 18)
                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 421, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(15, Short.MAX_VALUE))
        );

        jPanel10.setBackground(new java.awt.Color(0, 86, 86));
        jPanel10.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(153, 153, 153), 2));

        javax.swing.GroupLayout jPanel10Layout = new javax.swing.GroupLayout(jPanel10);
        jPanel10.setLayout(jPanel10Layout);
        jPanel10Layout.setHorizontalGroup(
            jPanel10Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 990, Short.MAX_VALUE)
        );
        jPanel10Layout.setVerticalGroup(
            jPanel10Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 85, Short.MAX_VALUE)
        );

        javax.swing.GroupLayout jPanel3Layout = new javax.swing.GroupLayout(jPanel3);
        jPanel3.setLayout(jPanel3Layout);
        jPanel3Layout.setHorizontalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addComponent(jPanel7, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                        .addComponent(jPanel9, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(jPanel3Layout.createSequentialGroup()
                        .addComponent(jPanel10, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, Short.MAX_VALUE)))
                .addContainerGap())
        );
        jPanel3Layout.setVerticalGroup(
            jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel3Layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addGroup(jPanel3Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel9, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jPanel7, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jPanel10, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        jTabbedPane1.addTab("Data Barang", jPanel3);

        jPanel2.setBackground(new java.awt.Color(0, 31, 69));

        jPanel5.setBackground(new java.awt.Color(0, 86, 86));
        jPanel5.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(153, 153, 153), 2));

        jLabel2.setFont(new java.awt.Font("Segoe UI Semibold", 0, 15)); // NOI18N
        jLabel2.setForeground(new java.awt.Color(255, 255, 255));
        jLabel2.setText("Input Transaksi");

        jLabel3.setFont(new java.awt.Font("Segoe UI Semibold", 0, 12)); // NOI18N
        jLabel3.setForeground(new java.awt.Color(255, 255, 255));
        jLabel3.setText("Pilih Barang :");

        jLabel4.setFont(new java.awt.Font("Segoe UI Semibold", 0, 12)); // NOI18N
        jLabel4.setForeground(new java.awt.Color(255, 255, 255));
        jLabel4.setText("Jenis Transaksi :");

        jLabel5.setFont(new java.awt.Font("Segoe UI Semibold", 0, 12)); // NOI18N
        jLabel5.setForeground(new java.awt.Color(255, 255, 255));
        jLabel5.setText("Jumlah :");

        jLabel6.setFont(new java.awt.Font("Segoe UI Semibold", 0, 12)); // NOI18N
        jLabel6.setForeground(new java.awt.Color(255, 255, 255));
        jLabel6.setText("Tanggal :");

        simpantransaksi.setBackground(new java.awt.Color(0, 30, 68));
        simpantransaksi.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        simpantransaksi.setForeground(new java.awt.Color(255, 255, 255));
        simpantransaksi.setText("Simpan Transaksi");
        simpantransaksi.addActionListener(this::simpantransaksiActionPerformed);

        formjenistransaksi.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Barang Masuk", "Barang Keluar" }));
        formjenistransaksi.addActionListener(this::formjenistransaksiActionPerformed);

        formpilihbarang.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "-- Pilih Barang --", "Item 1", "Item 2", "Item 3" }));
        formpilihbarang.addActionListener(this::formpilihbarangActionPerformed);

        jLabel14.setFont(new java.awt.Font("Segoe UI Semibold", 0, 12)); // NOI18N
        jLabel14.setForeground(new java.awt.Color(255, 255, 255));
        jLabel14.setText("Keterangan :");

        javax.swing.GroupLayout jPanel5Layout = new javax.swing.GroupLayout(jPanel5);
        jPanel5.setLayout(jPanel5Layout);
        jPanel5Layout.setHorizontalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel5Layout.createSequentialGroup()
                        .addGap(81, 81, 81)
                        .addComponent(jLabel2))
                    .addGroup(jPanel5Layout.createSequentialGroup()
                        .addGap(14, 14, 14)
                        .addGroup(jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                            .addComponent(formketerangan, javax.swing.GroupLayout.DEFAULT_SIZE, 239, Short.MAX_VALUE)
                            .addComponent(jLabel14, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, 113, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel3, javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(jLabel4, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, 113, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(jLabel5, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, 113, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(formjumlah, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, 239, Short.MAX_VALUE)
                            .addComponent(jLabel6, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.PREFERRED_SIZE, 113, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(formjenistransaksi, javax.swing.GroupLayout.Alignment.LEADING, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(formpilihbarang, javax.swing.GroupLayout.Alignment.LEADING, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(simpantransaksi, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(formtanggal, javax.swing.GroupLayout.Alignment.LEADING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))))
                .addContainerGap(21, Short.MAX_VALUE))
        );
        jPanel5Layout.setVerticalGroup(
            jPanel5Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel5Layout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(jLabel2)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel3)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(formpilihbarang, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel4)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(formjenistransaksi, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(12, 12, 12)
                .addComponent(jLabel5)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(formjumlah, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jLabel6)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(formtanggal, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(12, 12, 12)
                .addComponent(jLabel14)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(formketerangan, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(simpantransaksi, javax.swing.GroupLayout.DEFAULT_SIZE, 43, Short.MAX_VALUE)
                .addGap(14, 14, 14))
        );

        jPanel6.setBackground(new java.awt.Color(0, 84, 84));
        jPanel6.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(153, 153, 153), 2));

        jLabel7.setFont(new java.awt.Font("Segoe UI Semibold", 0, 15)); // NOI18N
        jLabel7.setForeground(new java.awt.Color(255, 255, 255));
        jLabel7.setText("Riwayat Transaksi");

        riwayattransaksi.setBackground(new java.awt.Color(255, 255, 255));
        riwayattransaksi.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(153, 153, 153), 2));
        riwayattransaksi.setForeground(new java.awt.Color(255, 255, 255));

        jTable1.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null},
                {null, null, null, null, null, null}
            },
            new String [] {
                "tanggal", "kode barang", "nama barang", "jenis", "jumlah", "keterangan"
            }
        ));
        riwayattransaksi.setViewportView(jTable1);
        if (jTable1.getColumnModel().getColumnCount() > 0) {
            jTable1.getColumnModel().getColumn(0).setHeaderValue("tanggal");
            jTable1.getColumnModel().getColumn(1).setHeaderValue("kode barang");
            jTable1.getColumnModel().getColumn(2).setHeaderValue("nama barang");
            jTable1.getColumnModel().getColumn(4).setHeaderValue("jumlah");
            jTable1.getColumnModel().getColumn(5).setHeaderValue("keterangan");
        }

        javax.swing.GroupLayout jPanel6Layout = new javax.swing.GroupLayout(jPanel6);
        jPanel6.setLayout(jPanel6Layout);
        jPanel6Layout.setHorizontalGroup(
            jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel6Layout.createSequentialGroup()
                .addGroup(jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel6Layout.createSequentialGroup()
                        .addGap(15, 15, 15)
                        .addComponent(riwayattransaksi, javax.swing.GroupLayout.PREFERRED_SIZE, 665, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGroup(jPanel6Layout.createSequentialGroup()
                        .addGap(26, 26, 26)
                        .addComponent(jLabel7)))
                .addContainerGap(10, Short.MAX_VALUE))
        );
        jPanel6Layout.setVerticalGroup(
            jPanel6Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel6Layout.createSequentialGroup()
                .addGap(11, 11, 11)
                .addComponent(jLabel7)
                .addGap(18, 18, 18)
                .addComponent(riwayattransaksi, javax.swing.GroupLayout.PREFERRED_SIZE, 420, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(14, Short.MAX_VALUE))
        );

        jPanel8.setBackground(new java.awt.Color(0, 84, 84));
        jPanel8.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(153, 153, 153), 2));

        javax.swing.GroupLayout jPanel8Layout = new javax.swing.GroupLayout(jPanel8);
        jPanel8.setLayout(jPanel8Layout);
        jPanel8Layout.setHorizontalGroup(
            jPanel8Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 987, Short.MAX_VALUE)
        );
        jPanel8Layout.setVerticalGroup(
            jPanel8Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 85, Short.MAX_VALUE)
        );

        javax.swing.GroupLayout jPanel2Layout = new javax.swing.GroupLayout(jPanel2);
        jPanel2.setLayout(jPanel2Layout);
        jPanel2Layout.setHorizontalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jPanel5, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jPanel6, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addComponent(jPanel8, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );
        jPanel2Layout.setVerticalGroup(
            jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel2Layout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addGroup(jPanel2Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel6, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(jPanel5, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(jPanel8, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(349, 349, 349))
        );

        jTabbedPane1.addTab("Transaksi Stok", jPanel2);

        jPanel4.setBackground(new java.awt.Color(0, 45, 69));

        jPanel11.setBackground(new java.awt.Color(0, 84, 84));
        jPanel11.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(153, 153, 153), 2));

        jLabel15.setFont(new java.awt.Font("Segoe UI Semibold", 0, 18)); // NOI18N
        jLabel15.setForeground(new java.awt.Color(255, 255, 255));
        jLabel15.setText("Laporan & Statistik Inventaris");

        jLabel16.setFont(new java.awt.Font("Segoe UI Variable", 1, 12)); // NOI18N
        jLabel16.setForeground(new java.awt.Color(255, 255, 255));
        jLabel16.setText("Periode:");

        periode.setModel(new javax.swing.DefaultComboBoxModel<>(new String[] { "Hari ini", "Minggu ini", "Bulan ini", "Tahun ini" }));
        periode.addActionListener(this::periodeActionPerformed);

        jPanel12.setBackground(new java.awt.Color(255, 255, 255));
        jPanel12.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(153, 153, 153), 2));

        jLabel17.setFont(new java.awt.Font("Segoe UI Semibold", 0, 13)); // NOI18N
        jLabel17.setText("Total Barang Keluar");

        totalbarangkeluar.setFont(new java.awt.Font("Segoe UI Semibold", 1, 24)); // NOI18N
        totalbarangkeluar.setForeground(new java.awt.Color(255, 0, 0));
        totalbarangkeluar.setText("0 unit");

        javax.swing.GroupLayout jPanel12Layout = new javax.swing.GroupLayout(jPanel12);
        jPanel12.setLayout(jPanel12Layout);
        jPanel12Layout.setHorizontalGroup(
            jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel12Layout.createSequentialGroup()
                .addGroup(jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel12Layout.createSequentialGroup()
                        .addGap(14, 14, 14)
                        .addComponent(jLabel17))
                    .addGroup(jPanel12Layout.createSequentialGroup()
                        .addGap(180, 180, 180)
                        .addComponent(totalbarangkeluar, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addContainerGap(186, Short.MAX_VALUE))
        );
        jPanel12Layout.setVerticalGroup(
            jPanel12Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel12Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel17)
                .addGap(28, 28, 28)
                .addComponent(totalbarangkeluar)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        jPanel15.setBackground(new java.awt.Color(255, 255, 255));
        jPanel15.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(153, 153, 153), 2));

        jLabel18.setFont(new java.awt.Font("Segoe UI Semibold", 0, 13)); // NOI18N
        jLabel18.setText("Total Barang Masuk");

        totalbarangmasuk.setFont(new java.awt.Font("Segoe UI Semibold", 1, 24)); // NOI18N
        totalbarangmasuk.setForeground(new java.awt.Color(0, 204, 51));
        totalbarangmasuk.setText("0 unit");

        javax.swing.GroupLayout jPanel15Layout = new javax.swing.GroupLayout(jPanel15);
        jPanel15.setLayout(jPanel15Layout);
        jPanel15Layout.setHorizontalGroup(
            jPanel15Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel15Layout.createSequentialGroup()
                .addGap(15, 15, 15)
                .addComponent(jLabel18)
                .addContainerGap(330, Short.MAX_VALUE))
            .addGroup(javax.swing.GroupLayout.Alignment.TRAILING, jPanel15Layout.createSequentialGroup()
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(totalbarangmasuk, javax.swing.GroupLayout.PREFERRED_SIZE, 105, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(147, 147, 147))
        );
        jPanel15Layout.setVerticalGroup(
            jPanel15Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel15Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel18)
                .addGap(29, 29, 29)
                .addComponent(totalbarangmasuk)
                .addContainerGap(66, Short.MAX_VALUE))
        );

        jPanel17.setBackground(new java.awt.Color(255, 255, 255));
        jPanel17.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(153, 153, 153), 2));

        topbarang_txt.setFont(new java.awt.Font("Segoe UI Semibold", 0, 13)); // NOI18N
        topbarang_txt.setText("Barang yang paling sering keluar");

        topbarang.setColumns(20);
        topbarang.setRows(5);
        jScrollPane1.setViewportView(topbarang);

        javax.swing.GroupLayout jPanel17Layout = new javax.swing.GroupLayout(jPanel17);
        jPanel17.setLayout(jPanel17Layout);
        jPanel17Layout.setHorizontalGroup(
            jPanel17Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel17Layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(jPanel17Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel17Layout.createSequentialGroup()
                        .addComponent(topbarang_txt)
                        .addGap(0, 761, Short.MAX_VALUE))
                    .addComponent(jScrollPane1))
                .addContainerGap())
        );
        jPanel17Layout.setVerticalGroup(
            jPanel17Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel17Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(topbarang_txt)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(20, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout jPanel11Layout = new javax.swing.GroupLayout(jPanel11);
        jPanel11.setLayout(jPanel11Layout);
        jPanel11Layout.setHorizontalGroup(
            jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel11Layout.createSequentialGroup()
                .addGroup(jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel11Layout.createSequentialGroup()
                        .addGap(25, 25, 25)
                        .addGroup(jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                            .addComponent(jPanel17, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addGroup(jPanel11Layout.createSequentialGroup()
                                .addComponent(jLabel16, javax.swing.GroupLayout.PREFERRED_SIZE, 58, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(periode, javax.swing.GroupLayout.PREFERRED_SIZE, 103, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(jPanel11Layout.createSequentialGroup()
                                .addComponent(jPanel12, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addGap(18, 18, 18)
                                .addComponent(jPanel15, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))))
                    .addGroup(jPanel11Layout.createSequentialGroup()
                        .addGap(368, 368, 368)
                        .addComponent(jLabel15)))
                .addGap(0, 0, Short.MAX_VALUE))
        );
        jPanel11Layout.setVerticalGroup(
            jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel11Layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addComponent(jLabel15)
                .addGap(18, 18, 18)
                .addGroup(jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(jLabel16)
                    .addComponent(periode, javax.swing.GroupLayout.PREFERRED_SIZE, 30, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(27, 27, 27)
                .addGroup(jPanel11Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING, false)
                    .addComponent(jPanel15, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(jPanel12, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jPanel17, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(50, Short.MAX_VALUE))
        );

        jPanel16.setBackground(new java.awt.Color(0, 84, 84));
        jPanel16.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(153, 153, 153), 2));

        javax.swing.GroupLayout jPanel16Layout = new javax.swing.GroupLayout(jPanel16);
        jPanel16.setLayout(jPanel16Layout);
        jPanel16Layout.setHorizontalGroup(
            jPanel16Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 981, Short.MAX_VALUE)
        );
        jPanel16Layout.setVerticalGroup(
            jPanel16Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGap(0, 439, Short.MAX_VALUE)
        );

        javax.swing.GroupLayout jPanel4Layout = new javax.swing.GroupLayout(jPanel4);
        jPanel4.setLayout(jPanel4Layout);
        jPanel4Layout.setHorizontalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jPanel11, javax.swing.GroupLayout.Alignment.TRAILING, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(jPanel4Layout.createSequentialGroup()
                        .addComponent(jPanel16, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 30, Short.MAX_VALUE))))
        );
        jPanel4Layout.setVerticalGroup(
            jPanel4Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel4Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jPanel11, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                .addComponent(jPanel16, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        jTabbedPane1.addTab("Laporan", jPanel4);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(jPanel1, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
            .addGroup(layout.createSequentialGroup()
                .addGap(0, 12, Short.MAX_VALUE)
                .addComponent(jTabbedPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 1000, javax.swing.GroupLayout.PREFERRED_SIZE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(jPanel1, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(jTabbedPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 667, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void formpilihbarangActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_formpilihbarangActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_formpilihbarangActionPerformed

    private void formjenistransaksiActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_formjenistransaksiActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_formjenistransaksiActionPerformed

    private void jButton7ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton7ActionPerformed
        // TODO add your handling code here:
        // 1. Ambil teks yang Anda paste ke formkodebarang
    String kode = formkodebarang.getText().trim(); // .trim() untuk menghapus spasi yang tak sengaja tersalin

    // 2. Cek apakah TextField kosong atau tidak
    if (kode.isEmpty()) {
        javax.swing.JOptionPane.showMessageDialog(this, "Masukkan atau Paste Kode Barang terlebih dahulu!");
        return;
    }

    // 3. Konfirmasi sebelum benar-benar menghapus
    int konfirmasi = javax.swing.JOptionPane.showConfirmDialog(this, 
            "Apakah Anda yakin ingin menghapus barang dengan kode: " + kode + "?", 
            "Konfirmasi Hapus", javax.swing.JOptionPane.YES_NO_OPTION);

    if (konfirmasi == javax.swing.JOptionPane.YES_OPTION) {
        // 4. Panggil fungsi hapus dari class DataKeTable
        DataKeTable dkt = new DataKeTable();
        dkt.hapusData(kode);

        // 5. Refresh tabel agar baris yang dihapus hilang dari layar
        dkt.tampilkanData((javax.swing.table.DefaultTableModel) jTable2.getModel());

        // 6. Bersihkan form setelah hapus
        formkodebarang.setText("");
        formnamabarang.setText("");
        formjumlahstok.setText("");
        formhargasatuan.setText("");
        
    }
    }//GEN-LAST:event_jButton7ActionPerformed

    private void formkodebarangActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_formkodebarangActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_formkodebarangActionPerformed

    private void formnamabarangActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_formnamabarangActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_formnamabarangActionPerformed

    private void formjumlahstokActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_formjumlahstokActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_formjumlahstokActionPerformed

    private void formhargasatuanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_formhargasatuanActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_formhargasatuanActionPerformed

    private void jButton5ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton5ActionPerformed
        // Contoh jika nama TextField Anda adalah jTextField1, dll.
        String kode = formkodebarang.getText(); 
        String nama = formnamabarang.getText();
        int stok = Integer.parseInt(formjumlahstok.getText());
        java.math.BigDecimal harga = new java.math.BigDecimal(formhargasatuan.getText());

        DataKeTable dkt = new DataKeTable();
        dkt.tambahData(kode, nama, stok, harga);

        // Refresh tabel agar data baru langsung muncul
        dkt.tampilkanData((DefaultTableModel) jTable2.getModel());
        
        formkodebarang.setText("");
        formnamabarang.setText("");
        formjumlahstok.setText("");
        formhargasatuan.setText("");
    }//GEN-LAST:event_jButton5ActionPerformed

    private void jScrollPane2MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jScrollPane2MouseClicked
        // TODO add your handling code here:
//        // 1. Dapatkan baris yang sedang diklik
//    int baris = jTable2.getSelectedRow();
//    
//    // 2. Ambil data dari kolom indeks 0 (Kode Barang)
//    // .toString() digunakan untuk memastikan data menjadi teks
//    String kode = jTable2.getValueAt(baris, 0).toString();
//    
//    // 3. Set teks ke TextField Kode Barang di form sebelah kiri
//    formkodebarang.setText(kode);
        
    }//GEN-LAST:event_jScrollPane2MouseClicked

    private void jButton8ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton8ActionPerformed
        // TODO add your handling code here:
        formkodebarang.setText("");
        formnamabarang.setText("");
        formjumlahstok.setText("");
        formhargasatuan.setText("");
    }//GEN-LAST:event_jButton8ActionPerformed

    private void jTable2MouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_jTable2MouseClicked
        // TODO add your handling code here:
        int baris = jTable2.getSelectedRow();
    
    // Pastikan ada baris yang terpilih
    if (baris != -1) {
        // 2. Ambil data dari kolom (0=Kode, 1=Nama, 2=Stok, 3=Harga)
        String kode  = jTable2.getValueAt(baris, 0).toString();
        String nama  = jTable2.getValueAt(baris, 1).toString();
        String stok  = jTable2.getValueAt(baris, 2).toString();
        String harga = jTable2.getValueAt(baris, 3).toString();
        
        
        // 3. Set ke TextField
        formkodebarang.setText(kode);
        formnamabarang.setText(nama);
        formjumlahstok.setText(stok);
        formhargasatuan.setText(harga);
    }
    }//GEN-LAST:event_jTable2MouseClicked

    private void jButton6ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton6ActionPerformed
        // TODO add your handling code here:
        try {
        // 1. Ambil data terbaru dari Form Input
        String kode = formkodebarang.getText();
        String nama = formnamabarang.getText();
        int stok = Integer.parseInt(formjumlahstok.getText());
        java.math.BigDecimal harga = new java.math.BigDecimal(formhargasatuan.getText());

        // 2. Panggil fungsi update dari class DataKeTable
        DataKeTable dkt = new DataKeTable();
        dkt.updateData(kode, nama, stok, harga);

        // 3. REFRESH TABEL agar perubahan langsung terlihat di JTable
        DefaultTableModel modelnya = (DefaultTableModel) jTable2.getModel();
        dkt.tampilkanData(modelnya);

        // 4. Bersihkan form (opsional)
        formkodebarang.setText("");
        formnamabarang.setText("");
        formjumlahstok.setText("");
        formhargasatuan.setText("");
        
    } catch (NumberFormatException e) {
        JOptionPane.showMessageDialog(this, "Stok dan Harga harus berupa angka!");
    }
        
        
    }//GEN-LAST:event_jButton6ActionPerformed

    private void periodeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_periodeActionPerformed
      String prd = periode.getSelectedItem().toString();
    
    // 2. Buat objek class database
    DataKeTable dkt = new DataKeTable();
    
    // 3. Panggil fungsi dengan 4 parameter yang benar
    // Pastikan 'topbarang_txt' adalah nama variabel JTextArea Anda
    dkt.tampilkanLaporan(prd, totalbarangkeluar, totalbarangmasuk, topbarang);

    }//GEN-LAST:event_periodeActionPerformed

    private void simpantransaksiActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_simpantransaksiActionPerformed
        // TODO add your handling code here:
   String barang = formpilihbarang.getSelectedItem().toString();
    String jenis = formjenistransaksi.getSelectedItem().toString();
    int jumlah = Integer.parseInt(formjumlah.getText());
    
    // Konversi tanggal dari JDateChooser
    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
    String tanggal = sdf.format(formtanggal.getDate());
    String keterangan = formketerangan.getText();

    DataKeTable dkt = new DataKeTable();
    dkt.simpanTransaksi(barang, jenis, jumlah, tanggal, keterangan);
    
    // Refresh tabel riwayat dan tabel data barang
    dkt.riwayattransaksi((DefaultTableModel) jTable1.getModel());
    dkt.tampilkanData((DefaultTableModel) jTable2.getModel());
    }//GEN-LAST:event_simpantransaksiActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) {
            logger.log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(() -> new databarang().setVisible(true));
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JTextField formhargasatuan;
    private javax.swing.JComboBox<String> formjenistransaksi;
    private javax.swing.JTextField formjumlah;
    private javax.swing.JTextField formjumlahstok;
    private javax.swing.JTextField formketerangan;
    private javax.swing.JTextField formkodebarang;
    private javax.swing.JTextField formnamabarang;
    private javax.swing.JComboBox<String> formpilihbarang;
    private com.toedter.calendar.JDateChooser formtanggal;
    private javax.swing.JButton jButton5;
    private javax.swing.JButton jButton6;
    private javax.swing.JButton jButton7;
    private javax.swing.JButton jButton8;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel10;
    private javax.swing.JLabel jLabel11;
    private javax.swing.JLabel jLabel12;
    private javax.swing.JLabel jLabel13;
    private javax.swing.JLabel jLabel14;
    private javax.swing.JLabel jLabel15;
    private javax.swing.JLabel jLabel16;
    private javax.swing.JLabel jLabel17;
    private javax.swing.JLabel jLabel18;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JLabel jLabel7;
    private javax.swing.JLabel jLabel8;
    private javax.swing.JLabel jLabel9;
    private javax.swing.JMenuItem jMenuItem1;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel10;
    private javax.swing.JPanel jPanel11;
    private javax.swing.JPanel jPanel12;
    private javax.swing.JPanel jPanel15;
    private javax.swing.JPanel jPanel16;
    private javax.swing.JPanel jPanel17;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JPanel jPanel6;
    private javax.swing.JPanel jPanel7;
    private javax.swing.JPanel jPanel8;
    private javax.swing.JPanel jPanel9;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JTabbedPane jTabbedPane1;
    private javax.swing.JTable jTable1;
    private javax.swing.JTable jTable2;
    private javax.swing.JComboBox<String> periode;
    private javax.swing.JScrollPane riwayattransaksi;
    private javax.swing.JButton simpantransaksi;
    private javax.swing.JTextArea topbarang;
    private javax.swing.JLabel topbarang_txt;
    private javax.swing.JLabel totalbarangkeluar;
    private javax.swing.JLabel totalbarangmasuk;
    // End of variables declaration//GEN-END:variables
}
