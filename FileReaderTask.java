import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class FileReaderTask implements Runnable {

    private final Path catalogPath;
    private final List<Book> catalog;
    private final Stats stats;

    public FileReaderTask(Path catalogPath, List<Book> catalog, Stats stats) {
        this.catalogPath = catalogPath;
        this.catalog = catalog;
        this.stats = stats;
    }
    @Override
    public void run() {
        try {
            List<String> lines = Files.readAllLines(catalogPath);

            for (String line : lines) {
                if (line == null || line.trim().isEmpty()) continue;
                String trimmed = line.trim();

                try {
                    Book b = BookParser.parseCatalogLine(trimmed);
                    catalog.add(b);
                    stats.setValidRecordsProcessed(stats.getValidRecordsProcessed() + 1);
                } catch (BookCatalogException e) {
                    stats.setErrorsEncountered(stats.getErrorsEncountered() + 1);
                    ErrorLogger.logFileLineError(catalogPath, trimmed, e);
                }
            }

        } catch (IOException io) {
            stats.setErrorsEncountered(stats.getErrorsEncountered() + 1);
            ErrorLogger.logUserInputError(catalogPath, "I/O", io);
        }
    }
}