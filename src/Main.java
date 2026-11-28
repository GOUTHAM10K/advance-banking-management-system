import java.util.Scanner;
import java.math.BigDecimal;
import java.util.List;

public class Main {

        public static void main(String[] args) {

                Scanner sc = new Scanner(System.in);
                BankService bank = new BankService();

                while (true) {

                        System.out.println("\n================================");
                        System.out.println(" ADVANCED BANKING MANAGEMENT SYSTEM");
                        System.out.println("================================");

                        System.out.println("1. Create Account");
                        System.out.println("2. Login");
                        System.out.println("3. Exit");

                        System.out.print("Enter your choice: ");

                        if (!sc.hasNextLine()) {
                                break;
                        }

                        String choice = sc.nextLine();

                        try {

                                switch (choice) {

                                        case "1":

                                                System.out.print("Enter customer name: ");
                                                String name = sc.nextLine();

                                                System.out.print("Enter 4-digit PIN: ");
                                                String pin = sc.nextLine();

                                                Account newAccount = bank.createAccount(name, pin);

                                                System.out.println(
                                                                "Account created successfully!");

                                                System.out.println(
                                                                "Customer Name: " +
                                                                                newAccount.getCustomerName());

                                                System.out.println(
                                                                "Account Number: " +
                                                                                newAccount.getAccountNumber());

                                                System.out.println(
                                                                "Balance: Rs. " +
                                                                                newAccount.getBalance());

                                                break;

                                        case "2":

                                                System.out.print("Enter account number: ");
                                                String accountNumber = sc.nextLine().trim();

                                                System.out.print("Enter PIN: ");
                                                String loginPin = sc.nextLine();

                                                Account account = bank.login(accountNumber, loginPin);

                                                if (account != null) {

                                                        System.out.println("Login successful!");

                                                        customerDashboard(sc, bank, account);

                                                } else {

                                                        System.out.println(
                                                                        "Invalid account number or PIN!");
                                                }

                                                break;

                                        case "3":

                                                System.out.println(
                                                                "Thank you for using our banking system.");

                                                sc.close();
                                                return;

                                        default:

                                                System.out.println("Invalid choice!");
                                }

                        } catch (Exception e) {

                                System.out.println("Error: " + e.getMessage());
                        }
                }

                sc.close();
        }

        // Customer dashboard
        public static void customerDashboard(
                        Scanner sc, BankService bank, Account account) {

                String accountNumber = account.getAccountNumber();

                while (true) {

                        System.out.println("\n================================");
                        System.out.println("       CUSTOMER DASHBOARD");
                        System.out.println("================================");

                        System.out.println(
                                        "Welcome, " + account.getCustomerName());

                        System.out.println("Account: " + accountNumber);

                        System.out.println("1. Deposit Money");
                        System.out.println("2. Withdraw Money");
                        System.out.println("3. Check Balance");
                        System.out.println("4. Transfer Money");
                        System.out.println("5. Transaction History");
                        System.out.println("6. Logout");

                        System.out.print("Enter your choice: ");

                        if (!sc.hasNextLine()) {
                                return;
                        }

                        String choice = sc.nextLine();

                        try {

                                switch (choice) {

                                        case "1":

                                                System.out.print("Enter deposit amount: ");

                                                BigDecimal depositAmount = new BigDecimal(sc.nextLine());

                                                bank.deposit(accountNumber, depositAmount);

                                                System.out.println(
                                                                "Money deposited successfully!");

                                                System.out.println(
                                                                "Current Balance: Rs. " +
                                                                                bank.checkBalance(accountNumber));

                                                break;

                                        case "2":

                                                System.out.print("Enter withdrawal amount: ");

                                                BigDecimal withdrawAmount = new BigDecimal(sc.nextLine());

                                                if (bank.withdraw(
                                                                accountNumber, withdrawAmount)) {

                                                        System.out.println(
                                                                        "Withdrawal successful!");

                                                        System.out.println(
                                                                        "Current Balance: Rs. " +
                                                                                        bank.checkBalance(
                                                                                                        accountNumber));

                                                } else {

                                                        System.out.println(
                                                                        "Insufficient balance!");
                                                }

                                                break;

                                        case "3":

                                                System.out.println(
                                                                "Current Balance: Rs. " +
                                                                                bank.checkBalance(accountNumber));

                                                break;

                                        case "4":

                                                System.out.print(
                                                                "Enter receiver account number: ");

                                                String receiver = sc.nextLine().trim();

                                                System.out.print("Enter transfer amount: ");

                                                BigDecimal transferAmount = new BigDecimal(sc.nextLine());

                                                bank.transfer(
                                                                accountNumber,
                                                                receiver,
                                                                transferAmount);

                                                System.out.println(
                                                                "Money transferred successfully!");

                                                System.out.println(
                                                                "Current Balance: Rs. " +
                                                                                bank.checkBalance(accountNumber));

                                                break;

                                        case "5":

                                                List<Transaction> transactions = bank
                                                                .getTransactionHistory(accountNumber);

                                                System.out.println(
                                                                "\n========== TRANSACTION HISTORY ==========");

                                                if (transactions.isEmpty()) {

                                                        System.out.println(
                                                                        "No transactions found.");

                                                } else {

                                                        System.out.printf(
                                                                        "%-6s %-18s %-18s %-25s%n",
                                                                        "ID", "TYPE", "AMOUNT", "DATE");

                                                        for (Transaction t : transactions) {

                                                                System.out.printf(
                                                                                "%-6d %-18s %-18s %-25s%n",
                                                                                t.getTransactionId(),
                                                                                t.getTransactionType(),
                                                                                t.getAmount().toPlainString(),
                                                                                t.getTransactionDate());
                                                        }
                                                }

                                                break;

                                        case "6":

                                                System.out.println("Logged out successfully!");
                                                return;

                                        default:

                                                System.out.println("Invalid choice!");
                                }

                        } catch (Exception e) {

                                System.out.println("Error: " + e.getMessage());
                        }
                }
        }
}