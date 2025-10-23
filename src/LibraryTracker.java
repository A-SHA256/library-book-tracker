import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Scanner;

public class LibraryTracker {
    SetUpConnection setUp = new SetUpConnection();
    Scanner sc = new Scanner(System.in);


    public void run() {
        setUp.createConfigFile();
        setUp.getCredentials(setUp.file.file);

        try{
            setUp.createConnection();
            if(setUp.conn == null) return;

            boolean running = true;
            while(running) {
                System.out.println();
                System.out.println("1. Add Book");
                System.out.println("2. View Tables");
                System.out.println("3. Borrow Book");
                System.out.println("4. Return Book");
                System.out.println("5. Exit");

                int option = sc.nextInt();
                sc.nextLine();

                switch(option) {
                    case 1 -> addBook();
                    case 2 -> viewTables();
                    case 3 -> borrowBook();
                    case 4 -> returnBook();
                    case 5 -> running = false;
                    default -> System.out.println("Invalid option");
                }
            }
            setUp.closeConnection();
        } catch (SQLException e) {
            System.out.println("SQL exception: " + e.getMessage());
            System.out.println();
            System.out.println(setUp.errorMessage);
        }
    }

    public void addBook() throws SQLException {
        System.out.print("Enter a book title: ");
        String title = sc.nextLine().trim();
        System.out.print("Enter a book author: ");
        String author = sc.nextLine().trim();
        if (title.isEmpty() || author.isEmpty())
        {
            System.out.println("Title and author cannot be empty.");
            return;
        }

        String q = "INSERT INTO books(title, author, available) VALUES(?, ?, true);";

        try(PreparedStatement ps = setUp.conn.prepareStatement(q)) {
            ps.setString(1, title);
            ps.setString(2, author);
            ps.executeUpdate();
        } catch(SQLException e) {
            setUp.errorMessage = "Failed to add book: " + e.getMessage();
            throw e;
        }
    }

    public void viewTables() throws SQLException {
        System.out.println("1. View Book Table");
        System.out.println("2. View Borrower Table");
        System.out.println("3. View Loan Table");
        int choice = sc.nextInt();
        sc.nextLine();

        String bookTable = "SELECT * FROM books;";
        String borTable = "SELECT * FROM borrower;";
        String loanTable = "SELECT * FROM loans;";

        try (Statement st = setUp.conn.createStatement()) {
            ResultSet res;

            switch (choice) {
                case 1 -> {
                    res = st.executeQuery(bookTable);
                    System.out.printf("%-5s | %-30s | %-20s | %-10s%n",
                            "ID", "Title", "Author", "Available");
                    System.out.println("-----------------------------------------------------------------");
                    while (res.next()) {
                        System.out.printf("%-5d | %-30s | %-20s | %-10s%n",
                                res.getInt("id"),
                                res.getString("title"),
                                res.getString("author"),
                                res.getBoolean("available") ? "Yes" : "No");
                    }
                }
                case 2 -> {
                    res = st.executeQuery(borTable);
                    System.out.printf("%-5s | %-25s%n", "ID", "Name");
                    System.out.println("---------------------------------------");
                    while (res.next()) {
                        System.out.printf("%-5d | %-25s%n",
                                res.getInt("id"),
                                res.getString("name"));
                    }
                }
                case 3 -> {
                    res = st.executeQuery(loanTable);
                    System.out.printf("%-5s | %-10s | %-10s | %-15s%n",
                            "ID", "Book ID", "Borrower ID", "Loan Date");
                    System.out.println("--------------------------------------------------------");
                    while (res.next()) {
                        System.out.printf("%-5d | %-10d | %-10d | %-15s%n",
                                res.getInt("id"),
                                res.getInt("book_id"),
                                res.getInt("borrower_id"),
                                res.getString("loan_date"));
                    }
                }
                default -> System.out.println("Invalid option");
            }
        } catch (SQLException e) {
            setUp.errorMessage = "Failed to view table: " + e.getMessage();
            throw e;
        }
    }


    public void borrowBook() throws SQLException {
        System.out.println("Enter a book ID: ");
        int bookId = sc.nextInt();
        sc.nextLine();
        System.out.println("Enter a borrower name: ");
        String borrowerName = sc.nextLine().trim().toLowerCase();

        int borrowerId  = 0;
        try{
            setUp.conn.setAutoCommit(false);
            String selectBookById = "SELECT * FROM books WHERE id = ?;";
            try(PreparedStatement pst0 = setUp.conn.prepareStatement(selectBookById)) {
                pst0.setInt(1, bookId);
                ResultSet res = pst0.executeQuery();
                if(!res.next()) {
                    System.out.println("No book with such ID");
                    return;
                }
            } catch (SQLException e) {
                setUp.errorMessage = "Failed fetching of book " + e.getMessage();
                throw e;
            }

            do {
                String selectBorrowerId = "SELECT id FROM borrower WHERE name = ?;";
                try(PreparedStatement pst1 = setUp.conn.prepareStatement(selectBorrowerId)) {
                    pst1.setString(1, borrowerName);
                    ResultSet checker = pst1.executeQuery();

                    while(checker.next()) {
                        borrowerId = checker.getInt(1);
                    }
                    if (borrowerId == 0) {
                        String insertNewBorrower = "INSERT INTO borrower(name) VALUES(?);";
                        try(PreparedStatement pst2 = setUp.conn.prepareStatement(insertNewBorrower)) {
                            pst2.setString(1, borrowerName);
                            pst2.executeUpdate();
                        } catch (SQLException e) {
                            setUp.errorMessage = "Failed insertion of new borrower: " + e.getMessage();
                            throw e;
                        }
                    }
                }
            } while (borrowerId == 0);

            String setNotAvailable = "UPDATE books SET available = false WHERE id = ? AND available = true;";
            try(PreparedStatement pst3 = setUp.conn.prepareStatement(setNotAvailable)) {
                pst3.setInt(1, bookId);
                pst3.executeUpdate();
            } catch (SQLException e) {
                setUp.errorMessage = "Failed to update availability: " + e.getMessage();
                throw e;
            }

            String insertNewLoan = "INSERT INTO loans(book_id, borrower_id, loan_date) VALUES(?, ?, ?);";
            try(PreparedStatement pst4 = setUp.conn.prepareStatement(insertNewLoan)) {
                pst4.setInt(1, bookId);
                pst4.setInt(2, borrowerId);
                pst4.setString(3, LocalDate.now().toString());
                pst4.executeUpdate();
            } catch (SQLException e) {
                setUp.errorMessage = "Failed to update availability: " + e.getMessage();
                throw e;
            }

            setUp.conn.commit();
            System.out.println("Book borrowed successfully");
        } catch(SQLException e) {
            rollBack();
            setUp.errorMessage = "Failed loan: " + e.getMessage();
            throw e;
        } finally {
            if(setUp.conn != null) setUp.conn.setAutoCommit(true);
        }
    }

    public void returnBook() throws SQLException {
        System.out.println("Enter a book ID to return: ");
        int bookId = sc.nextInt();
        sc.nextLine();
        System.out.println("Enter a borrower ID to return: ");
        int borrowerId = sc.nextInt();
        sc.nextLine();

        try{
            setUp.conn.setAutoCommit(false);
            int checker;
            String deleteLoan = "DELETE FROM loans WHERE book_id = ? AND borrower_id = ?;";
            try(PreparedStatement pst5 = setUp.conn.prepareStatement(deleteLoan)) {
                pst5.setInt(1, bookId);
                pst5.setInt(2, borrowerId);
                checker = pst5.executeUpdate();
            } catch (SQLException e) {
                setUp.errorMessage = "Failed to delete a loan: " + e.getMessage();
                throw e;
            }

            String setAvailable = "UPDATE books SET available = true WHERE id = ? AND available = false;";
            try(PreparedStatement pst6 = setUp.conn.prepareStatement(setAvailable)) {
                pst6.setInt(1, bookId);
                checker += pst6.executeUpdate();
            } catch (SQLException e) {
                setUp.errorMessage = "Failed to update availability: " + e.getMessage();
                throw e;
            }
            setUp.conn.commit();
            if (checker == 2) {
                System.out.println("Returned book successfully");
            } else {
                System.out.println("No such loan");
            }
        } catch (SQLException e) {
            rollBack();
            setUp.errorMessage = "Failed to commit: " + e.getMessage();
            throw e;
        } finally {
            if(setUp.conn != null) setUp.conn.setAutoCommit(true);
        }
    }

    public void rollBack() throws SQLException {
        try {
            if(!setUp.conn.isClosed()) {
                setUp.conn.rollback();
            }
        } catch(SQLException e) {
            setUp.errorMessage = "Failed rollback: " + e.getMessage();
            throw e;
        }
    }
}
