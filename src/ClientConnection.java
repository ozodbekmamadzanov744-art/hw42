import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.Writer;
import java.net.Socket;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.function.Function;

public class ClientConnection implements Runnable {
    private final Socket socket;

    private final Map<String, Function<String, String>> commands = new HashMap<>();

    public ClientConnection(Socket socket) {
        this.socket = socket;
        initCommands();
    }

    private void initCommands() {
        commands.put("date", msg -> LocalDate.now().toString());
        commands.put("time", msg -> LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        commands.put("reverse", msg -> {
            var text = msg.substring("reverse".length()).strip();
            return new StringBuilder(text).reverse().toString();
        });
        commands.put("upper", msg -> msg.substring("upper".length()).strip().toUpperCase());
    }

    @Override
    public void run() {
        handle();
    }

    private void handle() {
        System.out.printf("Подключен клиент: %s%n", socket);

        try (socket;
             Scanner reader = getReader(socket);
             PrintWriter writer = getWriter(socket)) {

            while (true) {
                String message = reader.nextLine().strip();
                System.out.printf("Got: %s%n", message);

                if (isQuitMsg(message)) {
                    System.out.println("Bye bye");
                    break;
                }

                var keyword = message.split(" ")[0].toLowerCase();
                var handler = commands.getOrDefault(keyword, msg -> msg);
                var response = handler.apply(message);

                sendResponse(response, writer);
            }
        } catch (NoSuchElementException ex) {
            System.out.println("Клиент закрыл соединение!");
        } catch (IOException e) {
            e.printStackTrace();
        }

        System.out.printf("Клиент отключен: %s%n", socket);
    }

    private static Scanner getReader(Socket socket) throws IOException {
        InputStream stream = socket.getInputStream();
        InputStreamReader input = new InputStreamReader(stream, "UTF-8");
        return new Scanner(input);
    }

    private static PrintWriter getWriter(Socket socket) throws IOException {
        OutputStream stream = socket.getOutputStream();
        return new PrintWriter(stream);
    }

    private static boolean isQuitMsg(String message) {
        return "bye".equals(message.toLowerCase());
    }

    private static void sendResponse(String response, Writer writer) throws IOException {
        writer.write(response);
        writer.write(System.lineSeparator());
        writer.flush();
    }
}
