
def call(Map config = [:]) {

    if (!config.message) {
        error "sendTelegram: 'message' parameter is required."
    }

    String credentialsId = config.credentialsId ?: 'telegram-bot-token'
    String chatId = config.chatId ?: env.TELEGRAM_CHAT_ID
    String parseMode = config.parseMode ?: 'HTML'

    if (!chatId) {
        error "sendTelegram: TELEGRAM_CHAT_ID is missing."
    }

    try {
        String payload = groovy.json.JsonOutput.toJson([
            chat_id: chatId,
            text: config.message,
            parse_mode: parseMode,
            disable_web_page_preview: true
        ])

        String response

        withCredentials([
            string(
                credentialsId: credentialsId,
                variable: 'BOT_TOKEN'
            )
        ]) {
            withEnv(["TELEGRAM_PAYLOAD=${payload}"]) {

                response = sh(
                    script: '''
                        set +x

                        curl --silent --show-error \
                             --request POST \
                             --header "Content-Type: application/json" \
                             --data-binary "$TELEGRAM_PAYLOAD" \
                             "https://api.telegram.org/bot${BOT_TOKEN}/sendMessage"
                    ''',
                    returnStdout: true
                ).trim()
            }
        }

        def result = new groovy.json.JsonSlurper().parseText(response)

        if (result.ok == true) {
            echo "Telegram notification sent successfully."
        } else {
            echo "Telegram API rejected the message: ${result.description}"
        }

    } catch (Exception e) {
        echo "Telegram notification error: ${e.getMessage()}"
    }
}
