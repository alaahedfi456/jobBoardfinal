package esprit.canditature.feignClient;

import esprit.canditature.exception.ResourceNotFoundException;
import esprit.canditature.exception.ServiceUnavailableException;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.stereotype.Component;

/** Translates HTTP error statuses from remote microservices into domain exceptions. */
@Component
public class FeignErrorDecoder implements ErrorDecoder {

    private final ErrorDecoder defaultDecoder = new Default();

    @Override
    public Exception decode(String methodKey, Response response) {
        String clientName = methodKey.contains("#")
                ? methodKey.substring(0, methodKey.indexOf('#'))
                : "Remote service";

        if (response.status() == 404) {
            return new ResourceNotFoundException("Remote resource not found in " + clientName);
        }
        if (response.status() == 503) {
            return new ServiceUnavailableException(clientName + " is unavailable");
        }
        return defaultDecoder.decode(methodKey, response);
    }
}
