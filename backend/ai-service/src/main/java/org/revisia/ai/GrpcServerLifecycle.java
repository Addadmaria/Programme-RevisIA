package org.revisia.ai;

import io.grpc.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

@Component
final class GrpcServerLifecycle implements SmartLifecycle {
    private final Server server;
    private volatile boolean running;
    GrpcServerLifecycle(QuizGeneratorEndpoint endpoint, @Value("${app.grpc-port}") int port,
            @Value("${app.service-token}") String token) {
        if (token.length() < 32) throw new IllegalArgumentException("SERVICE_TOKEN trop court.");
        byte[] expected = token.getBytes(StandardCharsets.UTF_8);
        ServerInterceptor guard = new ServerInterceptor() {
            @Override public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
                    ServerCall<ReqT, RespT> call, Metadata headers, ServerCallHandler<ReqT, RespT> next) {
                String supplied = headers.get(Metadata.Key.of("x-service-token", Metadata.ASCII_STRING_MARSHALLER));
                if (supplied == null || !MessageDigest.isEqual(expected, supplied.getBytes(StandardCharsets.UTF_8))) {
                    call.close(Status.UNAUTHENTICATED.withDescription("Service non authentifié."), new Metadata());
                    return new ServerCall.Listener<>() {};
                }
                return next.startCall(call, headers);
            }
        };
        server = ServerBuilder.forPort(port).maxInboundMessageSize(1024 * 1024)
                .addService(ServerInterceptors.intercept(endpoint, guard)).build();
    }
    @Override public void start() {
        try { server.start(); running = true; }
        catch (java.io.IOException e) { throw new IllegalStateException("Démarrage gRPC impossible.", e); }
    }
    @Override public void stop() {
        running = false; server.shutdown();
        try { if (!server.awaitTermination(5, TimeUnit.SECONDS)) server.shutdownNow(); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); server.shutdownNow(); }
    }
    @Override public boolean isRunning() { return running; }
}
