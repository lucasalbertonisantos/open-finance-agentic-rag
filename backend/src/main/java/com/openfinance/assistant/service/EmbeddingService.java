package com.openfinance.assistant.service;

import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import ai.djl.huggingface.tokenizers.Encoding;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import com.openfinance.assistant.utils.ModelFileUtils;
import com.openfinance.assistant.utils.TokenCounterUtils;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Converts texts into embeddings with the multilingual-e5-small model, run by ONNX Runtime.
 *
 * <p>
 * Each text gets the prefix the model was trained with: {@code passage:} for chunks and
 * {@code query:} for questions. The model returns one vector per token; their average, using
 * only real tokens, is normalized to length 1, so that comparing two embeddings measures only
 * their direction, that is, their meaning.
 *
 * <p>
 * The model file, about 450 MB, is loaded on first use, not when the application starts.
 */
@Slf4j
@Service
public class EmbeddingService {

	private static final String OUTPUT = "last_hidden_state";

	private final TokenCounterUtils tokenizer;

	private final ModelFileUtils modelFiles;

	private final EmbeddingSettings settings;

	private volatile OrtSession session;

	/**
	 * Creates the service from the {@code openfinance.embedding.*} properties. The model is
	 * only loaded on first use.
	 *
	 * @param tokenizer tokenizer of the model
	 * @param modelFiles provider of the cached model file
	 * @param modelUrl address of the ONNX file, pinned to a revision
	 * @param modelSha256 SHA-256 of the ONNX file
	 * @param cacheDirectory folder where the model file is kept
	 * @param downloadTimeout longest time to download the model file
	 * @param passagePrefix prefix of chunks
	 * @param queryPrefix prefix of questions
	 * @param maxTokens largest number of tokens the model accepts
	 */
	@Autowired
	public EmbeddingService(TokenCounterUtils tokenizer, ModelFileUtils modelFiles,
			@Value("${openfinance.embedding.model-url}") String modelUrl,
			@Value("${openfinance.embedding.model-sha256}") String modelSha256,
			@Value("${openfinance.embedding.cache-directory}") Path cacheDirectory,
			@Value("${openfinance.embedding.download-timeout}") Duration downloadTimeout,
			@Value("${openfinance.embedding.passage-prefix}") String passagePrefix,
			@Value("${openfinance.embedding.query-prefix}") String queryPrefix,
			@Value("${openfinance.embedding.max-tokens}") int maxTokens) {
		this(tokenizer, modelFiles, new EmbeddingSettings(modelUrl, modelSha256, cacheDirectory, downloadTimeout,
				passagePrefix, queryPrefix, maxTokens));
	}

	/**
	 * Creates the service with its settings, as tests do. The model is only loaded on first
	 * use.
	 *
	 * @param tokenizer tokenizer of the model
	 * @param modelFiles provider of the cached model file
	 * @param settings model file, prefixes and limits
	 */
	EmbeddingService(TokenCounterUtils tokenizer, ModelFileUtils modelFiles, EmbeddingSettings settings) {
		this.tokenizer = tokenizer;
		this.modelFiles = modelFiles;
		this.settings = settings;
	}

	/**
	 * Calculates the embedding of a chunk.
	 *
	 * @param text text of the chunk
	 * @return the normalized embedding
	 */
	public float[] embedPassage(String text) {
		return embed(settings.passagePrefix() + " " + text);
	}

	/**
	 * Calculates the embedding of a question.
	 *
	 * @param text text of the question
	 * @return the normalized embedding
	 */
	public float[] embedQuery(String text) {
		return embed(settings.queryPrefix() + " " + text);
	}

	/**
	 * Releases the model.
	 */
	@PreDestroy
	public void close() {
		if (session != null) {
			try {
				session.close();
			}
			catch (OrtException ex) {
				log.warn("Could not close the embedding model", ex);
			}
		}
	}

	/**
	 * Runs the model on a text that already has its prefix.
	 *
	 * @param text text with its prefix
	 * @return the normalized embedding
	 * @throws IllegalArgumentException if the text is longer than the model accepts
	 */
	private float[] embed(String text) {
		Encoding encoding = tokenizer.encode(text);
		long[] ids = encoding.getIds();
		if (ids.length > settings.maxTokens()) {
			throw new IllegalArgumentException(
					"Text has " + ids.length + " tokens; the model accepts " + settings.maxTokens());
		}
		long[] attentionMask = encoding.getAttentionMask();
		float[][] tokenVectors = run(ids, attentionMask, encoding.getTypeIds());
		return normalize(meanPool(tokenVectors, attentionMask));
	}

	/**
	 * Runs the model and returns one vector per token.
	 *
	 * @param ids token ids
	 * @param attentionMask 1 for real tokens and 0 for padding
	 * @param typeIds segment of each token
	 * @return the vector of each token
	 */
	private float[][] run(long[] ids, long[] attentionMask, long[] typeIds) {
		OrtEnvironment environment = OrtEnvironment.getEnvironment();
		OrtSession model = session();
		Map<String, OnnxTensor> inputs = new HashMap<>();
		try {
			addInput(inputs, model, environment, "input_ids", ids);
			addInput(inputs, model, environment, "attention_mask", attentionMask);
			addInput(inputs, model, environment, "token_type_ids", typeIds);
			try (OrtSession.Result result = model.run(inputs)) {
				float[][][] output = (float[][][]) result.get(OUTPUT).orElseThrow().getValue();
				return output[0];
			}
		}
		catch (OrtException ex) {
			throw new IllegalStateException("The embedding model failed", ex);
		}
		finally {
			inputs.values().forEach(OnnxTensor::close);
		}
	}

	/**
	 * Adds an input tensor, if the model has an input with that name.
	 *
	 * @param inputs inputs of the model
	 * @param model loaded model
	 * @param environment ONNX Runtime environment
	 * @param name name of the input
	 * @param values values of the input, for one text
	 * @throws OrtException if the tensor cannot be created
	 */
	private void addInput(Map<String, OnnxTensor> inputs, OrtSession model, OrtEnvironment environment, String name,
			long[] values) throws OrtException {
		if (model.getInputNames().contains(name)) {
			inputs.put(name, OnnxTensor.createTensor(environment, new long[][] { values }));
		}
	}

	/**
	 * Returns the loaded model, loading it on first use.
	 *
	 * @return the model session
	 */
	private OrtSession session() {
		OrtSession current = session;
		if (current == null) {
			synchronized (this) {
				current = session;
				if (current == null) {
					current = load();
					session = current;
				}
			}
		}
		return current;
	}

	/**
	 * Loads the model from the cached file, downloading it first if needed.
	 *
	 * @return the model session
	 */
	private OrtSession load() {
		Path file = modelFiles.cachedFile(settings.modelUrl(), settings.modelSha256(), settings.cacheDirectory(),
				settings.downloadTimeout());
		log.info("Loading embedding model {}", file);
		try {
			return OrtEnvironment.getEnvironment().createSession(file.toString(), new OrtSession.SessionOptions());
		}
		catch (OrtException ex) {
			throw new IllegalStateException("Could not load the embedding model " + file, ex);
		}
	}

	/**
	 * Averages the vectors of the real tokens, ignoring padding.
	 *
	 * @param tokenVectors vector of each token
	 * @param attentionMask 1 for real tokens and 0 for padding
	 * @return the average vector
	 */
	static float[] meanPool(float[][] tokenVectors, long[] attentionMask) {
		float[] sum = new float[tokenVectors[0].length];
		int count = 0;
		for (int token = 0; token < tokenVectors.length; token++) {
			if (attentionMask[token] == 1) {
				for (int dimension = 0; dimension < sum.length; dimension++) {
					sum[dimension] += tokenVectors[token][dimension];
				}
				count++;
			}
		}
		for (int dimension = 0; dimension < sum.length; dimension++) {
			sum[dimension] /= Math.max(count, 1);
		}
		return sum;
	}

	/**
	 * Scales a vector to length 1.
	 *
	 * @param vector vector to scale
	 * @return the vector with length 1, or the vector itself if all its values are zero
	 */
	static float[] normalize(float[] vector) {
		double squares = 0;
		for (float value : vector) {
			squares += value * value;
		}
		double length = Math.sqrt(squares);
		if (length == 0) {
			return vector;
		}
		float[] normalized = new float[vector.length];
		for (int i = 0; i < vector.length; i++) {
			normalized[i] = (float) (vector[i] / length);
		}
		return normalized;
	}

	/**
	 * Settings of the embedding model.
	 *
	 * @param modelUrl address of the ONNX file, pinned to a revision
	 * @param modelSha256 SHA-256 of the ONNX file
	 * @param cacheDirectory folder where the model file is kept
	 * @param downloadTimeout longest time to download the model file
	 * @param passagePrefix prefix of chunks, such as {@code passage:}
	 * @param queryPrefix prefix of questions, such as {@code query:}
	 * @param maxTokens largest number of tokens the model accepts
	 */
	public record EmbeddingSettings(String modelUrl, String modelSha256, Path cacheDirectory, Duration downloadTimeout,
			String passagePrefix, String queryPrefix, int maxTokens) {
	}

}
