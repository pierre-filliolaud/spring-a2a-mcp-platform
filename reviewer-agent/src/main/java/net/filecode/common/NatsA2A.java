package net.filecode.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.nats.client.Connection;
import io.nats.client.Message;
import io.nats.client.Nats;

import java.time.Duration;
import java.util.function.Function;

public class NatsA2A {
    private final Connection nc;
    private final ObjectMapper om = new ObjectMapper();

    public NatsA2A(String natsUrl) throws Exception {
        this.nc = Nats.connect(natsUrl);
    }

    public ObjectMapper om() { return om; }

    public <T> T request(String subject, Object req, Class<T> respType) throws Exception {
        byte[] body = om.writeValueAsBytes(req);
        Message msg = nc.request(subject, body, Duration.ofSeconds(30));
        if (msg == null) throw new IllegalStateException("No reply from " + subject);
        return om.readValue(msg.getData(), respType);
    }

    public void subscribe(String subject, Function<byte[], byte[]> handler) {
        nc.createDispatcher(message -> {
            try {
                byte[] reply = handler.apply(message.getData());
                if (message.getReplyTo() != null) nc.publish(message.getReplyTo(), reply);
            } catch (Exception ignored) {}
        }).subscribe(subject);
    }
}