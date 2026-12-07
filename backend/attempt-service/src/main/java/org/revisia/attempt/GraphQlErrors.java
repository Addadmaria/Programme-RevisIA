package org.revisia.attempt;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class GraphQlErrors extends DataFetcherExceptionResolverAdapter {
    @Override
    protected GraphQLError resolveToSingleError(Throwable error, DataFetchingEnvironment environment) {
        if (error instanceof ResponseStatusException response) {
            ErrorType type = switch (response.getStatusCode().value()) {
                case 400, 409 -> ErrorType.BAD_REQUEST;
                case 401 -> ErrorType.UNAUTHORIZED;
                case 403 -> ErrorType.FORBIDDEN;
                case 404 -> ErrorType.NOT_FOUND;
                default -> ErrorType.INTERNAL_ERROR;
            };
            return GraphqlErrorBuilder.newError(environment).errorType(type)
                    .message(response.getReason() == null ? "Requête impossible." : response.getReason()).build();
        }
        if (error instanceof AccessDeniedException) {
            return GraphqlErrorBuilder.newError(environment).errorType(ErrorType.FORBIDDEN)
                    .message("Vous n'avez pas accès à ces données.").build();
        }
        return null;
    }
}
