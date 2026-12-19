package io.mobilegraph.runtime.core.domain

import kotlinx.serialization.Serializable

/**
 * Generation parameters extracted from a chat completion request.
 *
 * This is the internal representation passed to inference backends,
 * decoupled from the OpenAI request schema.
 */
@Serializable
public data class GenerationParams(
    /**
     * Sampling temperature (0.0 = deterministic, 2.0 = very random).
     * Controls the "creativity" of the AI. Low values make it precise and predictable,
     * while high values make it more diverse and adventurous.
     */
    val temperature: Double = 0.7,

    /**
     * Nucleus sampling probability mass.
     * Filters the vocabulary to only include tokens that make up the top P% of probability.
     * Helps in balancing diversity and quality.
     */
    val topP: Double = 1.0,

    /**
     * Top-k sampling.
     * Limits the AI's choices to the K most likely next words.
     * Ignores the "long tail" of low-probability words to prevent nonsense.
     */
    val topK: Int = 40,

    /**
     * Maximum tokens to generate.
     * The hard limit on how long the AI's response can be.
     */
    val maxTokens: Int = 2048,

    /** Stop sequences that halt generation. */
    val stopSequences: List<String> = emptyList(),

    /**
     * Presence penalty (-2.0 to 2.0).
     * The "Topic-Changer." Punishes the AI for talking about concepts it has already
     * mentioned, encouraging it to move on to new ideas.
     */
    val presencePenalty: Double = 0.0,

    /**
     * Frequency penalty (-2.0 to 2.0).
     * The "Word-Hater." Punishes the AI for using the exact same word repeatedly.
     * Higher values force the AI to use a more diverse vocabulary and synonyms.
     */
    val frequencyPenalty: Double = 0.0,

    /**
     * Random seed for reproducibility.
     * The "Time Machine." If set to a specific number, the AI will always give the
     * exact same answer for the same prompt, which is essential for testing and debugging.
     */
    val seed: Int? = null,
) {
    public companion object {
        /**
         * Creates [GenerationParams] from a [ChatCompletionRequest],
         * applying defaults where the request doesn't specify values.
         */
        public fun fromRequest(request: ChatCompletionRequest): GenerationParams =
            GenerationParams(
                temperature = request.temperature ?: 0.7,
                topP = request.topP ?: 1.0,
                maxTokens = request.maxTokens ?: 2048,
                stopSequences = request.stop ?: emptyList(),
                presencePenalty = request.presencePenalty ?: 0.0,
                frequencyPenalty = request.frequencyPenalty ?: 0.0,
                seed = request.seed,
            )
    }
}