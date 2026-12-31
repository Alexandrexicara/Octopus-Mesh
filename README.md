# Octopus Mesh

Aplicativo Android experimental de comunicação local, sem depender de internet para trocar mensagens entre aparelhos próximos.

## Objetivo
Criar uma rede comunitária em que cada aparelho participante possa encaminhar mensagens para outros aparelhos conectados, formando múltiplos saltos (multi-hop).

## Estado atual
Esta primeira versão prepara a estrutura Android e a camada inicial de comunicação local com Google Nearby Connections. Ela ainda é um protótipo: retransmissão multi-hop, execução confiável em segundo plano, armazenamento local, criptografia ponta a ponta e testes de alcance precisam ser implementados e validados.

## Tecnologias
- Kotlin e Android nativo
- Google Nearby Connections (Bluetooth, BLE e Wi-Fi por baixo dos panos)
- Protocolo de mensagens com ID único, TTL e prevenção de duplicatas (a implementar)
- Room/SQLite para histórico local (próxima etapa)
- Backend opcional futuro para cadastro e sincronização, sem ser necessário para comunicação local
- LoRa como possível integração futura com hardware dedicado

## Requisitos
- Android Studio
- JDK 17
- Android SDK 35
- Celulares Android com Google Play Services para testar Nearby Connections

## Abrir o projeto
1. Baixe ou clone este repositório.
2. Abra a pasta no Android Studio.
3. Aguarde o Gradle sincronizar.
4. Execute em dois celulares Android reais para os testes de comunicação.

## Princípios
- O modo local deve funcionar sem internet.
- Não exigir conta ou servidor para trocar mensagens localmente.
- Não prometer alcance fixo: distância depende do aparelho, antenas, ambiente e obstáculos.
- Pedir consentimento antes de conectar aparelhos desconhecidos.
- Nunca retransmitir mensagens indefinidamente: usar identificador único e limite de saltos.

Consulte docs/ARCHITECTURE.md para o desenho técnico.
