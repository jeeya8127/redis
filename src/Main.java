import model.StorageService;
import controller.commandController;
import network.TcpServer;

public class Main {
    public static void main(String[] args) {
        StorageService storage = new StorageService();
        commandController controller = new commandController(storage);
        TcpServer server = new TcpServer(6379, controller);
        server.start();
    }
}