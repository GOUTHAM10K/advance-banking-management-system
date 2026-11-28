import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

public class BankService {

        // Create account
        public Account createAccount(
                        String name, String pin) throws Exception {

                if (name == null || name.isBlank()) {
                        throw new IllegalArgumentException(
                                        "Customer name cannot be empty.");
                }

                if (pin == null || !pin.matches("[0-9]{4}")) {
                        throw new IllegalArgumentException(
                                        "PIN must contain exactly 4 digits.");
                }

                String accountNumber = "BANK" +
                                UUID.randomUUID().toString()
                                                .replace("-", "")
                                                .substring(0, 12);

                String pinHash = PinUtil.hashPin(pin);

                String sql = "INSERT INTO accounts " +
                                "(customer_name, account_number, " +
                                "pin_hash, balance) VALUES (?, ?, ?, ?)";

                try (Connection con = DBConnection.getConnection();
                                PreparedStatement ps = con.prepareStatement(sql)) {

                        ps.setString(1, name);
                        ps.setString(2, accountNumber);
                        ps.setString(3, pinHash);
                        ps.setBigDecimal(4, BigDecimal.ZERO);

                        ps.executeUpdate();

                        return new Account(
                                        name, accountNumber, BigDecimal.ZERO);
                }
        }

        // Customer login
        public Account login(String accountNumber,
                        String pin) throws Exception {

                String sql = "SELECT * FROM accounts " +
                                "WHERE account_number = ?";

                try (Connection con = DBConnection.getConnection();
                                PreparedStatement ps = con.prepareStatement(sql)) {

                        ps.setString(1, accountNumber);

                        try (ResultSet rs = ps.executeQuery()) {

                                if (rs.next()) {

                                        String storedHash = rs.getString("pin_hash");

                                        if (PinUtil.verifyPin(pin, storedHash)) {

                                                return new Account(
                                                                rs.getString("customer_name"),
                                                                rs.getString("account_number"),
                                                                rs.getBigDecimal("balance"));
                                        }
                                }

                                return null;
                        }
                }
        }

        // Validate amount
        private void validateAmount(BigDecimal amount) {

                if (amount == null ||
                                amount.compareTo(BigDecimal.ZERO) <= 0 ||
                                amount.stripTrailingZeros().scale() > 2 ||
                                amount.compareTo(
                                                new BigDecimal("9999999999999.99")) > 0) {

                        throw new IllegalArgumentException(
                                        "Enter a valid positive amount.");
                }
        }

        // Deposit money
        public void deposit(String accountNumber,
                        BigDecimal amount) throws SQLException {

                validateAmount(amount);

                String sql = "UPDATE accounts " +
                                "SET balance = balance + ? " +
                                "WHERE account_number = ?";

                try (Connection con = DBConnection.getConnection()) {

                        con.setAutoCommit(false);

                        try (PreparedStatement ps = con.prepareStatement(sql)) {

                                ps.setBigDecimal(1, amount);
                                ps.setString(2, accountNumber);

                                if (ps.executeUpdate() != 1) {
                                        throw new SQLException("Account not found.");
                                }

                                recordTransaction(
                                                con, accountNumber, "DEPOSIT", amount);

                                con.commit();

                        } catch (SQLException e) {

                                con.rollback();
                                throw e;
                        }
                }
        }

        // Withdraw money
        public boolean withdraw(String accountNumber,
                        BigDecimal amount) throws SQLException {

                validateAmount(amount);

                String sql = "UPDATE accounts " +
                                "SET balance = balance - ? " +
                                "WHERE account_number = ? " +
                                "AND balance >= ?";

                try (Connection con = DBConnection.getConnection()) {

                        con.setAutoCommit(false);

                        try (PreparedStatement ps = con.prepareStatement(sql)) {

                                ps.setBigDecimal(1, amount);
                                ps.setString(2, accountNumber);
                                ps.setBigDecimal(3, amount);

                                if (ps.executeUpdate() == 0) {

                                        con.rollback();
                                        return false;
                                }

                                recordTransaction(
                                                con, accountNumber, "WITHDRAWAL", amount);

                                con.commit();

                                return true;

                        } catch (SQLException e) {

                                con.rollback();
                                throw e;
                        }
                }
        }

        // Check balance
        public BigDecimal checkBalance(String accountNumber)
                        throws SQLException {

                String sql = "SELECT balance FROM accounts " +
                                "WHERE account_number = ?";

                try (Connection con = DBConnection.getConnection();
                                PreparedStatement ps = con.prepareStatement(sql)) {

                        ps.setString(1, accountNumber);

                        try (ResultSet rs = ps.executeQuery()) {

                                if (rs.next()) {
                                        return rs.getBigDecimal("balance");
                                }

                                throw new SQLException("Account not found.");
                        }
                }
        }

        // Transfer money
        public void transfer(String sender,
                        String receiver,
                        BigDecimal amount) throws SQLException {

                validateAmount(amount);

                sender = sender.trim();
                receiver = receiver.trim();

                if (sender.equalsIgnoreCase(receiver)) {

                        throw new IllegalArgumentException(
                                        "Cannot transfer money to your own account.");
                }

                String debitSql = "UPDATE accounts " +
                                "SET balance = balance - ? " +
                                "WHERE account_number = ? AND balance >= ?";

                String creditSql = "UPDATE accounts " +
                                "SET balance = balance + ? " +
                                "WHERE account_number = ?";

                try (Connection con = DBConnection.getConnection()) {

                        con.setAutoCommit(false);

                        try (PreparedStatement debit = con.prepareStatement(debitSql);

                                        PreparedStatement credit = con.prepareStatement(creditSql)) {

                                // Deduct money from sender
                                debit.setBigDecimal(1, amount);
                                debit.setString(2, sender);
                                debit.setBigDecimal(3, amount);

                                if (debit.executeUpdate() != 1) {

                                        throw new SQLException(
                                                        "Insufficient balance or sender not found.");
                                }

                                // Add money to receiver
                                credit.setBigDecimal(1, amount);
                                credit.setString(2, receiver);

                                if (credit.executeUpdate() != 1) {

                                        throw new SQLException(
                                                        "Receiver account not found.");
                                }

                                // Record sender transaction
                                recordTransaction(
                                                con, sender, "TRANSFER_OUT", amount);

                                // Record receiver transaction
                                recordTransaction(
                                                con, receiver, "TRANSFER_IN", amount);

                                // Save all changes
                                con.commit();

                        } catch (SQLException e) {

                                // Undo all changes if anything fails
                                con.rollback();
                                throw e;
                        }
                }
        }

        // Retrieve transaction history
        public List<Transaction> getTransactionHistory(
                        String accountNumber) throws SQLException {

                List<Transaction> transactions = new ArrayList<>();

                String sql = "SELECT t.transaction_id, " +
                                "t.transaction_type, t.amount, " +
                                "t.transaction_date " +
                                "FROM transactions t " +
                                "JOIN accounts a " +
                                "ON t.account_id = a.account_id " +
                                "WHERE a.account_number = ? " +
                                "ORDER BY t.transaction_date DESC, " +
                                "t.transaction_id DESC";

                try (Connection con = DBConnection.getConnection();
                                PreparedStatement ps = con.prepareStatement(sql)) {

                        ps.setString(1, accountNumber);

                        try (ResultSet rs = ps.executeQuery()) {

                                while (rs.next()) {

                                        Transaction transaction = new Transaction(
                                                        rs.getInt("transaction_id"),
                                                        rs.getString("transaction_type"),
                                                        rs.getBigDecimal("amount"),
                                                        rs.getTimestamp("transaction_date"));

                                        transactions.add(transaction);
                                }
                        }
                }

                return transactions;
        }

        // Record transaction in database
        private void recordTransaction(
                        Connection con,
                        String accountNumber,
                        String type,
                        BigDecimal amount) throws SQLException {

                String sql = "INSERT INTO transactions " +
                                "(account_id, transaction_type, amount) " +
                                "SELECT account_id, ?, ? FROM accounts " +
                                "WHERE account_number = ?";

                try (PreparedStatement ps = con.prepareStatement(sql)) {

                        ps.setString(1, type);
                        ps.setBigDecimal(2, amount);
                        ps.setString(3, accountNumber);

                        if (ps.executeUpdate() != 1) {

                                throw new SQLException(
                                                "Transaction recording failed.");
                        }
                }
        }
}