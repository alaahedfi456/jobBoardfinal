package esprit.canditature;

import esprit.canditature.exception.ResourceNotFoundException;
import esprit.canditature.exception.ServiceUnavailableException;
import esprit.canditature.feignClient.FeignErrorDecoder;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class FeignErrorDecoderTest {

    private final FeignErrorDecoder decoder = new FeignErrorDecoder();

    private static Response response(int status) {
        Request request = Request.create(Request.HttpMethod.GET, "http://CANDIDAT/candidates/1",
                Map.of(), null, StandardCharsets.UTF_8, null);
        return Response.builder()
                .status(status)
                .reason("Status " + status)
                .request(request)
                .headers(Map.of())
                .build();
    }

    @Test
    void maps404ToResourceNotFoundException() {
        Exception ex = decoder.decode("CandidatClient#findById(Long)", response(404));
        assertInstanceOf(ResourceNotFoundException.class, ex);
    }

    @Test
    void maps503ToServiceUnavailableException() {
        Exception ex = decoder.decode("CandidatClient#findById(Long)", response(503));
        assertInstanceOf(ServiceUnavailableException.class, ex);
    }
}
