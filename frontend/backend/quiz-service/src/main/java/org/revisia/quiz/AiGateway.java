package org.revisia.quiz;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.stub.MetadataUtils;
import jakarta.annotation.PreDestroy;
import org.revisia.proto.GenerateRequest;
import org.revisia.proto.QuizGeneratorGrpc;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class AiGateway {
    private final ManagedChannel channel;
    private final QuizGeneratorGrpc.QuizGeneratorBlockingStub stub;
    public AiGateway(@Value("${app.ai-host:localhost}") String host,
                     @Value("${app.ai-grpc-port:9094}") int port,
                     @Value("${app.service-token}") String serviceToken) {
        channel = ManagedChannelBuilder.forAddress(host, port).usePlaintext().maxInboundMessageSize(2 * 1024 * 1024).build();
        Metadata headers = new Metadata();
        headers.put(Metadata.Key.of("x-service-token", Metadata.ASCII_STRING_MARSHALLER), serviceToken);
        stub = QuizGeneratorGrpc.newBlockingStub(channel).withInterceptors(MetadataUtils.newAttachHeadersInterceptor(headers));
    }
    public Generated generate(String courseText, Difficulty difficulty, int count) {
        var reply = stub.withDeadlineAfter(180, TimeUnit.SECONDS).generate(GenerateRequest.newBuilder()
            .setCourseText(courseText).setDifficulty(difficulty.name()).setQuestionCount(count).build());
        List<QuestionSpec> questions = reply.getQuestionsList().stream()
            .map(question -> new QuestionSpec(question.getPrompt(), question.getOptionsList(), question.getCorrectIndex(), question.getExplanation())).toList();
        return new Generated(questions, reply.getSource());
    }
    @PreDestroy public void close() { channel.shutdownNow(); }
    public record Generated(List<QuestionSpec> questions, String source) {}
}
