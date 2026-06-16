import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.Writer;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Scanner;

public class ClientConnection implements Runnable {
    private static final List<String> NAMES = List.of(
            "Erdar", "Matvey", "Nina", "Ozodbek", "Dmitriy",
            "Vera", "Olga", "Igor", "Egor", "Gul"
    );
    private static final List<ClientConnection> connections = new ArrayList<>();

    private final Socket socket;
    private final String name;
    private PrintWriter writer;

    public ClientConnection(Socket socket) {
        this.socket = socket;
        this.name = generateName();
    }

    private static String generateName() {
        var random = new Random();
        var index = random.nextInt(NAMES.size());
        return NAMES.get(index);
    }

    @Override
    public void run() {
        handle();
    }

    private void handle() {
        System.out.printf("Подключен клиент: %s (%s)%n", name, socket);

        try (socket;
             Scanner reader = getReader(socket);
             PrintWriter w = getWriter(socket)) {

            this.writer = w;
            connections.add(this);

            while (true) {
                String message = reader.nextLine().strip();
                System.out.printf("Got from %s: %s%n", name, message);

                if (isQuitMsg(message)) {
                    System.out.println(name + " попрощался");
                    break;
                }
                var fullMessage = name + ": " + message;
                broadcast(fullMessage, this);
            }
        } catch (NoSuchElementException ex) {
            System.out.println(name + " закрыл соединение!");
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            connections.remove(this);
        }

        System.out.printf("Клиент отключен: %s (%s)%n", name, socket);
    }
    private static void broadcast(String message, ClientConnection sender) {
        for (var connection : connections) {
            if (connection != sender) {
                try {
                    sendResponse(message, connection.writer);
                } catch (IOException e) {
                    System.out.println("Не удалось отправить сообщение " + connection.name);
                }
            }
        }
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