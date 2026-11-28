
import java.math.BigDecimal;

public class Account {

    private String customerName;
    private String accountNumber;
    private BigDecimal balance;

    public Account(String customerName,
            String accountNumber,
            BigDecimal balance) {

        this.customerName = customerName;
        this.accountNumber = accountNumber;
        this.balance = balance;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public BigDecimal getBalance() {
        return balance;
    }
}