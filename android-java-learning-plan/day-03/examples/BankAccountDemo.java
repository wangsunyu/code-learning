public class BankAccountDemo {
    public static void main(String[] args) {
        BankAccount acc1 = new BankAccount("Alice", 1000);
        BankAccount acc2 = new BankAccount("Bob");

        acc1.deposit(500);
        acc2.deposit(200);

        System.out.println(acc1.getOwner() + " 余额: " + acc1.getBalance());
        System.out.println(acc2.getOwner() + " 余额: " + acc2.getBalance());
        System.out.println("总账户数: " + BankAccount.getAccountCount());
    }
}

class BankAccount {
    private static int accountCount = 0;

    private String owner;
    private double balance;

    public BankAccount(String owner, double initialBalance) {
        this.owner = owner;
        this.balance = initialBalance;
        accountCount++;
    }

    public BankAccount(String owner) {
        this(owner, 0);
    }

    public void deposit(double amount) {
        if (amount > 0) {
            balance += amount;
        }
    }

    public boolean withdraw(double amount) {
        if (amount > 0 && balance >= amount) {
            balance -= amount;
            return true;
        }
        return false;
    }

    public String getOwner() {
        return owner;
    }

    public double getBalance() {
        return balance;
    }

    public static int getAccountCount() {
        return accountCount;
    }
}
