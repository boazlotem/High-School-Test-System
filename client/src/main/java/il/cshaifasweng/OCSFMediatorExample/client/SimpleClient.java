package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import javafx.scene.Node;
import org.greenrobot.eventbus.EventBus;
import il.cshaifasweng.OCSFMediatorExample.client.ocsf.AbstractClient;

// The client's single connection to the server. Everything the server sends arrives at
// handleMessageFromServer and is posted onto the EventBus, so screens never talk to this
// class to receive replies - they just subscribe. To send, call getClient().sendToServer().
public class SimpleClient extends AbstractClient
{
	private static SimpleClient client = null;

	// the address the singleton is built from, set by the connect screen
	// before the first getClient() call
	private static String host = "localhost";
	private static int port = 3000;

	// Private so the only way to reach this class is through getClient().
	private SimpleClient(String host, int port) {

		super(host, port);
		client= this;
	}

	// Called on the OCSF listening thread for everything the server sends. It only puts the
	// message on the EventBus; the subscribed screen decides what to do with it. Anything
	// that is not a Message is ignored. Because this is not the JavaFX thread, subscribers
	// must wrap any UI change in Platform.runLater().
	@Override
	protected void handleMessageFromServer(Object msg) {
		if (msg instanceof Message)
		{
			Message message = (Message) msg;
			EventBus.getDefault().post(message);
		}
	}
	// sets the server address used by the next openConnection() call.
	// if the client was already built (a previous connect attempt failed),
	// the existing instance is re-pointed instead of leaving it on the old host
	public static void configure(String newHost, int newPort)
	{
		host = newHost;
		port = newPort;
		if (client != null)
		{
			client.setHost(newHost);
			client.setPort(newPort);
		}
	}

	// Returns the one shared client, building it on first use from whatever address
	// configure() last set. Note this only creates the object; the caller still has to
	// call openConnection().
	public static SimpleClient getClient()
	{
		if (client == null)
		{
			client = new SimpleClient(host, port);
		}
		return client;
	}

	// returns the client only if it has already been created, never builds one.
	// used on shutdown so quitting from the connect screen does not open a connection
	public static SimpleClient getClientIfExists()
	{
		return client;
	}
}
