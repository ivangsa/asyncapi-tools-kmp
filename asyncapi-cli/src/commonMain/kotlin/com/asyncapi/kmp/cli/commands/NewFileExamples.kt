package com.asyncapi.kmp.cli.commands

/**
 * Example documents of `new file -e <name>`: verbatim copies of the files in `assets/examples/` of the upstream CLI v6.3.1
 * (Apache-2.0, Copyright AsyncAPI Initiative; same license as this project).
 *
 * Upstream: assets/examples/{default-example.yaml,default-example.json,tutorial.yml}
 */
internal object NewFileExamples {
    const val DEFAULT_YAML = "default-example.yaml"
    const val DEFAULT_JSON = "default-example.json"

    /** Example file name -> content, in upstream directory order. */
    val all: Map<String, String> = linkedMapOf(
        "default-example.yaml" to
        "asyncapi: 3.1.0\n" +
        "info:\n" +
        "  title: Account Service\n" +
        "  version: 1.0.0\n" +
        "  description: This service is in charge of processing user signups\n" +
        "channels:\n" +
        "  userSignedUp:\n" +
        "    address: user/signedup\n" +
        "    messages:\n" +
        "      UserSignedUp:\n" +
        "        \$ref: '#/components/messages/UserSignedUp'\n" +
        "operations:\n" +
        "  onUserSignUp:\n" +
        "    action: receive\n" +
        "    channel:\n" +
        "      \$ref: '#/channels/userSignedUp'\n" +
        "    messages:\n" +
        "      - \$ref: '#/channels/userSignedUp/messages/UserSignedUp'\n" +
        "components:\n" +
        "  messages:\n" +
        "    UserSignedUp:\n" +
        "      payload:\n" +
        "        type: object\n" +
        "        properties:\n" +
        "          displayName:\n" +
        "            type: string\n" +
        "            description: Name of the user\n" +
        "          email:\n" +
        "            type: string\n" +
        "            format: email\n" +
        "            description: Email of the user",
        "default-example.json" to
        "{\n" +
        "    \"asyncapi\": \"3.1.0\",\n" +
        "    \"info\": {\n" +
        "      \"title\": \"Account Service\",\n" +
        "      \"version\": \"1.0.0\",\n" +
        "      \"description\": \"This service is in charge of processing user signups\"\n" +
        "    },\n" +
        "    \"channels\": {\n" +
        "      \"userSignedUp\": {\n" +
        "        \"address\": \"user/signedup\",\n" +
        "        \"messages\": {\n" +
        "          \"UserSignedUp\": {\n" +
        "            \"\$ref\": \"#/components/messages/UserSignedUp\"\n" +
        "          }\n" +
        "        }\n" +
        "      }\n" +
        "    },\n" +
        "    \"operations\": {\n" +
        "      \"onUserSignUp\": {\n" +
        "        \"action\": \"receive\",\n" +
        "        \"channel\": {\n" +
        "          \"\$ref\": \"#/channels/userSignedUp\"\n" +
        "        },\n" +
        "        \"messages\": [\n" +
        "          {\n" +
        "            \"\$ref\": \"#/channels/userSignedUp/messages/UserSignedUp\"\n" +
        "          }\n" +
        "        ]\n" +
        "      }\n" +
        "    },\n" +
        "    \"components\": {\n" +
        "      \"messages\": {\n" +
        "        \"UserSignedUp\": {\n" +
        "          \"payload\": {\n" +
        "            \"type\": \"object\",\n" +
        "            \"properties\": {\n" +
        "              \"displayName\": {\n" +
        "                \"type\": \"string\",\n" +
        "                \"description\": \"Name of the user\"\n" +
        "              },\n" +
        "              \"email\": {\n" +
        "                \"type\": \"string\",\n" +
        "                \"format\": \"email\",\n" +
        "                \"description\": \"Email of the user\"\n" +
        "              }\n" +
        "            }\n" +
        "          }\n" +
        "        }\n" +
        "      }\n" +
        "    }\n" +
        "  }",
        "tutorial.yml" to
        "asyncapi: 3.0.0\n" +
        "info:\n" +
        "  title: Streetlights App\n" +
        "  version: '1.0.0'\n" +
        "  description: |\n" +
        "    The Smartylighting Streetlights application allows you\n" +
        "    to remotely manage the city lights.\n" +
        "  license:\n" +
        "    name: Apache 2.0\n" +
        "    url: 'https://www.apache.org/licenses/LICENSE-2.0'\n" +
        "servers:\n" +
        "  mosquitto:\n" +
        "    host: test.mosquitto.org\n" +
        "    protocol: mqtt\n" +
        "channels:\n" +
        "  lightMeasured:\n" +
        "    address: 'light/measured'\n" +
        "    messages:\n" +
        "      lightMeasuredMessage:\n" +
        "        name: LightMeasured\n" +
        "        payload:\n" +
        "          type: object\n" +
        "          properties:\n" +
        "            id:\n" +
        "              type: integer\n" +
        "              minimum: 0\n" +
        "              description: Id of the streetlight.\n" +
        "            lumens:\n" +
        "              type: integer\n" +
        "              minimum: 0\n" +
        "              description: Light intensity measured in lumens.\n" +
        "            sentAt:\n" +
        "              type: string\n" +
        "              format: date-time\n" +
        "              description: Date and time when the message was sent.\n" +
        "operations:\n" +
        "  onLightMeasured:\n" +
        "    action: receive\n" +
        "    summary: Information about environmental lighting conditions for a particular streetlight.\n" +
        "    channel:\n" +
        "      \$ref: '#/channels/lightMeasured'",
    )
}
