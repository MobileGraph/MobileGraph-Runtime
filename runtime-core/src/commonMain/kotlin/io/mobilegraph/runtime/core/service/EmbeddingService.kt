package io.mobilegraph.runtime.core.service

import io.mobilegraph.runtime.common.RuntimeResult
import io.mobilegraph.runtime.core.domain.EmbeddingRequest
import io.mobilegraph.runtime.core.domain.EmbeddingResponse

/**
 * Service responsible for processing embedding requests.
 */
public interface EmbeddingService {

    /**
     * Generates embeddings for the given input texts.
     *
     * @param request the embedding request
     * @return the embedding response or an error
     */
    public suspend fun embed(
        request: EmbeddingRequest,
    ): RuntimeResult<EmbeddingResponse>
}
