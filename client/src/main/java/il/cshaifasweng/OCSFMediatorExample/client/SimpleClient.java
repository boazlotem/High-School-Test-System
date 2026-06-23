package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import javafx.scene.Node;
import org.greenrobot.eventbus.EventBus;
import il.cshaifasweng.OCSFMediatorExample.client.ocsf.AbstractClient;

public class SimpleClient extends AbstractClient
{
	private static SimpleClient client = null;

	private SimpleClient(String host, int port) {

		super(host, port);
		client= this;
	}

	@Override
	protected void handleMessageFromServer(Object msg) {
		if (msg instanceof Message)
		{
			Message message = (Message) msg;
			EventBus.getDefault().post(message);
		}
	}
	public static SimpleClient getClient()
	{
		if (client == null)
		{
			client = new SimpleClient("localhost", 3000);
		}
		return client;
	}
}
