def call(Map config = [:]) {
    // Validate required parameters
    if (!config.message) {
        error "sendTelegram: 'message' parameter is required."
    }

    String credentialsId = config.credentialsId ?: 'telegram-bot-token'
    String chatId = config.chatId ?: env.TELEGRAM_CHAT_ID
    String parseMode = config.parseMode ?: 'HTML'

    if (!chatId) {
        error "sendTelegram: 'chatId' parameter or 'TELEGRAM_CHAT_ID' env var is required."
    }

    withCredentials([string(credentialsId: credentialsId, variable: 'BOT_TOKEN')]) {
        def payload = groovy.json.JsonOutput.toJson([
            chat_id: chatId,
            text: config.message,
            parse_mode: parseMode,
            disable_web_page_preview: true
        ])

        sh """
            curl -s -X POST "https://api.telegram.org/bot\${BOT_TOKEN}/sendMessage" \
                 -H "Content-Type: application/json" \
                 -d '${payload.replace("'", "'\\''")}' > /dev/null
        """
    }
}
