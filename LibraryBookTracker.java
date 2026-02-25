import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class LibraryBookTracker {
public static void main(String[] args) {
        Stats stats = new Stats(0, 0, 0, 0);
        Path catalogPath = null;
        try {
            if (args.length < 2) {
                InsufficientArgumentsException ex = new InsufficientArgumentsException(
                        "You must provide 2 arguments: <catalogFile.txt> <operation>");
                ErrorLogger.logUserInputError(Path.of("."), "NO ARGUMENTS", ex);
                throw ex;
            }
            String fileArg = args[0];
            if (!fileArg.endsWith(".txt")) {
                InvalidFileNameException ex = new InvalidFileNameException("Catalog file must end with .txt");
                catalogPath = Path.of(fileArg);
                ErrorLogger.logUserInputError(catalogPath, fileArg, ex);
                throw ex;
            }
            catalogPath = Paths.get(fileArg);
            ensureCatalogFileExists(catalogPath);
            List<Book> catalog = new ArrayList<>();
            Thread fileThread = new Thread(new FileReaderTask(catalogPath, catalog, stats));
            fileThread.start();
            fileThread.join();

            Thread opThread = new Thread(new OperationAnalyzerTask(args[1], catalogPath, catalog, stats));
            opThread.start();
            opThread.join();
        } catch (InvalidFileNameException | InsufficientArgumentsException e) {
            stats.setErrorsEncountered(stats.getErrorsEncountered() + 1);
            System.err.println("Error: " + e.getMessage());

        } catch (Exception ex) {
            stats.setErrorsEncountered(stats.getErrorsEncountered() + 1);
            System.err.println("Unexpected error: " + ex.getMessage());
            if (catalogPath != null) {
                ErrorLogger.logUserInputError(
                        catalogPath,
                        (args.length >= 2 ? args[1] : "N/A"),
                        ex );
            }
        } finally {
            System.out.println();
            System.out.println("=== Statistics ===");
            System.out.println("Valid records processed: " + stats.getValidRecordsProcessed());
            System.out.println("Search results: " + stats.getSearchResults());
            System.out.println("Books added: " + stats.getBooksAdded());
            System.out.println("Errors encountered: " + stats.getErrorsEncountered());
            System.out.println("Thank you for using the Library Book Tracker.");
        }
    }
    private static void ensureCatalogFileExists(Path catalogPath) throws java.io.IOException {
        Path parent = catalogPath.getParent();
        if (parent != null) java.nio.file.Files.createDirectories(parent);
        if (!java.nio.file.Files.exists(catalogPath)) java.nio.file.Files.createFile(catalogPath);
    }
}