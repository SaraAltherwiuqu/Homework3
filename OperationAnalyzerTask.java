import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class OperationAnalyzerTask implements Runnable {
    private static final String ROW_FMT = "%-30s %-20s %-15s %5d%n";
    private final String opRaw;
    private final Path catalogPath;
    private final List<Book> catalog;
    private final Stats stats;

    public OperationAnalyzerTask(String opRaw, Path catalogPath, List<Book> catalog, Stats stats) {
        this.opRaw = opRaw;
        this.catalogPath = catalogPath;
        this.catalog = catalog;
        this.stats = stats;
    }

    @Override
    public void run() {
        String op = opRaw == null ? "" : opRaw.trim();
        try {
            if (isExactly13Digits(op)) {
                List<Book> matches = searchByIsbn(catalog, op);

                if (matches.size() > 1) {
                    DuplicateISBNException ex = new DuplicateISBNException(
                            "More than one book found with ISBN: " + op);
                    ErrorLogger.logUserInputError(catalogPath, op, ex);
                    throw ex;
                }

                printHeader();
                if (matches.size() == 1) printBook(matches.get(0));

                stats.setSearchResults(matches.size());
                stats.setBooksAdded(0);
                return;
            }
            if (looksLikeNewRecord(op)) {
                try {
                    Book newBook = BookParser.parseNewRecord(op);
                    for (Book b : catalog) {
                        if (b.getIsbn().equals(newBook.getIsbn())) {
                            DuplicateISBNException ex = new DuplicateISBNException("ISBN already exists");
                            ErrorLogger.logUserInputError(catalogPath, op, ex);
                            throw ex;}
                    }
                    catalog.add(newBook);
                    catalog.sort(Comparator.comparing(b -> b.getTitle().toLowerCase()));
                try {
                 writeCatalogFile(catalogPath, catalog);
                } catch (IOException io) {
                 stats.setErrorsEncountered(stats.getErrorsEncountered() + 1);
                 System.err.println("I/O Error: " + io.getMessage());
                 ErrorLogger.logUserInputError(catalogPath, "I/O", io);
                }
                    printHeader();
                    printBook(newBook);
                    stats.setBooksAdded(1);
                    stats.setSearchResults(0);

                } catch (BookCatalogException e) {
                    stats.setErrorsEncountered(stats.getErrorsEncountered() + 1);
                    System.err.println("Error: " + e.getMessage());
                    ErrorLogger.logUserInputError(catalogPath, op, e);
                }
                return;
            }
            if (op.contains(":") && op.split(":", -1).length != 4) {
                MalformedBookEntryException ex = new MalformedBookEntryException(
                        "New book record must be: title:author:isbn:copies");
                stats.setErrorsEncountered(stats.getErrorsEncountered() + 1);
                System.err.println("Error: " + ex.getMessage());
                ErrorLogger.logUserInputError(catalogPath, op, ex);
                return;
            }
            List<Book> matches = searchByTitleKeyword(catalog, op);
            printHeader();
            for (Book b : matches) printBook(b);

            stats.setSearchResults(matches.size());
            stats.setBooksAdded(0);

        } catch (BookCatalogException e) {
            stats.setErrorsEncountered(stats.getErrorsEncountered() + 1);
            System.err.println("Error: " + e.getMessage());
            ErrorLogger.logUserInputError(catalogPath, op, e);
        }
    }

    private static void writeCatalogFile(Path catalogPath, List<Book> catalog) throws IOException {
        List<String> out = new ArrayList<>();
        for (Book b : catalog) out.add(b.toCatalogLine());
        Files.write(catalogPath, out,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING);
    }

    private static boolean isExactly13Digits(String s) {
        return s != null && s.matches("\\d{13}");
    }
    private static boolean looksLikeNewRecord(String s) {
        return s != null && s.split(":", -1).length == 4;
    }
    private static List<Book> searchByTitleKeyword(List<Book> catalog, String keyword) {
        List<Book> results = new ArrayList<>();
        String k = keyword.toLowerCase();
        for (Book b : catalog) if (b.getTitle().toLowerCase().contains(k)) results.add(b);
        return results;
    }
    private static List<Book> searchByIsbn(List<Book> catalog, String isbn) {
        List<Book> results = new ArrayList<>();
        for (Book b : catalog) if (b.getIsbn().equals(isbn)) results.add(b);
        return results;
    }
    private static void printHeader() {
        System.out.printf("%-30s %-20s %-15s %5s%n", "Title", "Author", "ISBN", "Copy");
        System.out.println("--------------------------------------------------------------------------");
    }
    private static void printBook(Book b) {
        System.out.printf(ROW_FMT, b.getTitle(), b.getAuthor(), b.getIsbn(), b.getCopies());
    }
}