import java.io.*;
import java.time.LocalDateTime;
import java.util.*;

public class LibraryBookTracker {

    static int validRecords = 0;
    static int searchResults = 0;
    static int booksAdded = 0;
    static int errors = 0;

    public static void main(String[] args) {

        try {
            // ARG CHECK 
            if (args.length < 2)
                throw new InsufficientArgumentsException("Need catalog file and operation argument");

            String fileName = args[0];
            String operation = args[1];

            if (!fileName.endsWith(".txt"))
                throw new InvalidFileNameException("File must end with .txt");

            File file = new File(fileName);

            if (file.getParentFile() != null) {
             file.getParentFile().mkdirs();
            }
            file.createNewFile();

            File errorLog;
            if (file.getParent() != null) {
             errorLog = new File(file.getParent(), "errors.log");
            } else {
             errorLog = new File("errors.log");
            }
            errorLog.createNewFile();

            List<Book> books = loadBooks(file, errorLog);

            // Decide Operation 
            if (operation.matches("\\d{13}")) {
                searchByISBN(books, operation);
            }
            else if (operation.split(":").length == 4) {
                addBook(books, operation, file, errorLog);
            }
            else {
                searchByTitle(books, operation);
            }

        } catch (BookCatalogException | IOException e) {
            logError("ARGS", e.getMessage(), args.length > 1 ? args[1] : "NO_ARG");
            System.out.println("ERROR: " + e.getMessage());
            errors++;
        }
        finally {
            //  STATS 
            System.out.println("\n===== STATISTICS =====");
            System.out.println("Valid records: " + validRecords);
            System.out.println("Search results: " + searchResults);
            System.out.println("Books added: " + booksAdded);
            System.out.println("Errors: " + errors);
            System.out.println("\nThank you for using the Library Book Tracker.");
        }
    }

    //  LOAD BOOKS 
    static List<Book> loadBooks(File file, File errorLog) throws IOException {
        List<Book> books = new ArrayList<>();
        BufferedReader br = new BufferedReader(new FileReader(file));
        String line;

        while ((line = br.readLine()) != null) {
            try {
                String[] p = line.split(":");
                if (p.length != 4)
                    throw new MalformedBookEntryException("Missing fields");

                String title = p[0].trim();
                String author = p[1].trim();
                String isbn = p[2].trim();
                int copies = Integer.parseInt(p[3].trim());

                if (title.isEmpty() || author.isEmpty())
                    throw new MalformedBookEntryException("Title or Author empty");

                if (!isbn.matches("\\d{13}"))
                    throw new InvalidISBNException("ISBN must be 13 digits");

                if (copies <= 0)
                    throw new MalformedBookEntryException("Copies must be positive");

                books.add(new Book(title, author, isbn, copies));
                validRecords++;

            } catch (Exception e) {
                errors++;
                logError(line, e.getMessage(), errorLog.getAbsolutePath());
            }
        }
        br.close();
        return books;
    }

    //  SEARCH TITLE 
    static void searchByTitle(List<Book> books, String keyword) {
        printHeader();
        for (Book b : books) {
            if (b.title.toLowerCase().contains(keyword.toLowerCase())) {
                printBook(b);
                searchResults++;
            }
        }
    }

    //  SEARCH ISBN 
    static void searchByISBN(List<Book> books, String isbn) throws DuplicateISBNException {
        printHeader();
        int count = 0;
        for (Book b : books) {
            if (b.isbn.equals(isbn)) {
                printBook(b);
                count++;
                searchResults++;
            }
        }
        if (count > 1)
            throw new DuplicateISBNException("More than one book with same ISBN");
    }

    //  ADD BOOK 
    static void addBook(List<Book> books, String input, File file, File errorLog) throws IOException, BookCatalogException {
        String[] p = input.split(":");

        if (p.length != 4)
            throw new MalformedBookEntryException("Wrong format for new book");

        String title = p[0].trim();
        String author = p[1].trim();
        String isbn = p[2].trim();
        int copies;

        if (title.isEmpty() || author.isEmpty())
            throw new MalformedBookEntryException("Title or Author empty");

        if (!isbn.matches("\\d{13}"))
            throw new InvalidISBNException("ISBN invalid");

        try {
            copies = Integer.parseInt(p[3].trim());
        } catch (Exception e) {
            throw new MalformedBookEntryException("Copies must be integer");
        }

        if (copies <= 0)
            throw new MalformedBookEntryException("Copies must be positive");

        Book newBook = new Book(title, author, isbn, copies);
        books.add(newBook);
        booksAdded++;

        // SORT by title
        books.sort(Comparator.comparing(b -> b.title));

        // SAVE FILE
        BufferedWriter bw = new BufferedWriter(new FileWriter(file));
        for (Book b : books) {
            bw.write(b.title + ":" + b.author + ":" + b.isbn + ":" + b.copies);
            bw.newLine();
        }
        bw.close();

        printHeader();
        printBook(newBook);
    }

    //  PRINT 
    static void printHeader() {
        System.out.printf("%-30s %-20s %-15s %5s%n", "Title", "Author", "ISBN", "Copies");
        System.out.println("---------------------------------------------------------------------");
    }

    static void printBook(Book b) {
        System.out.printf("%-30s %-20s %-15s %5d%n", b.title, b.author, b.isbn, b.copies);
    }

    //  LOG ERROR 
    static void logError(String text, String msg, String path) {
        try {
            BufferedWriter bw = new BufferedWriter(new FileWriter(path, true));
            bw.write("[" + LocalDateTime.now() + "] \"" + text + "\" - " + msg);
            bw.newLine();
            bw.close();
        } catch (IOException e) {}
    }
}