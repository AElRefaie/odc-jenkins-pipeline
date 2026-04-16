def call(Map cfg = [:]) {
    String tokenUrl = (cfg.tokenUrl ?: env.TOKEN_URL)?.trim()
    String baseUrl  = (cfg.baseUrl  ?: env.BASE_URL)?.trim()
    String oauthCredsId = (cfg.oauthCredentialsId ?: 'oauth-client') as String
    if (!tokenUrl || !baseUrl) {
        error "selectAsset: missing required inputs (tokenUrl/baseUrl)"
    }

    // Get OAuth token
    def tok = getOAuthToken(tokenUrl: tokenUrl, oauthCredentialsId: oauthCredsId, scope: cfg.scope ?: '')
    String token = tok.access_token as String

    // Retrieve all assets
    def resp = httpRequest(
        url: "${baseUrl}/api/asset-repository/v1/assets?limit=1000",
        httpMode: 'GET',
        acceptType: 'APPLICATION_JSON',
        customHeaders: [[name: 'Authorization', value: "Bearer ${token}", maskValue: true]],
        validResponseCodes: '200:299',
        timeout: 60
    )
    def payload = readJSON text: resp.content
    def assets = (payload?.results ?: payload).collect { [id: it.assetKey, name: it.name] }
    if (!assets || assets.isEmpty()) error "No assets returned from Outsystems API"

    // Present dropdown to user
    def choices = assets.collect { "${it.id} | ${it.name}" }
    def params = [choice(name: 'ASSET_ID', choices: choices.join('\n'), description: 'Select Outsystems Application')]
    def userInput = input(id: 'SelectAsset', message: 'Choose an application', parameters: params)
    def selectedAssetId = userInput.split(' | ')[0]
    echo "Selected Asset ID: ${selectedAssetId}"
    return selectedAssetId
}
