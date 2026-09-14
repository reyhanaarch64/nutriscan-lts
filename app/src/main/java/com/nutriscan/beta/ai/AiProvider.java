package com.nutriscan.beta.ai;

import com.nutriscan.beta.model.ApiKeyModel;

public interface AiProvider {

    String analyze(ApiKeyModel key, String imageBase64, String prompt) throws Exception;

    String getProviderId();
}
