# Octopus Mesh

Protótipo Android de mensagens locais entre celulares, sem internet e sem Wi-Fi. O transporte atual usa Bluetooth Low Energy (BLE) integrado ao próprio aparelho.

## O que está implementado no código

- Anúncio e busca BLE pelo UUID privado do Octopus.
- Serviço GATT com característica de mensagens e notificações.
- Conexão GATT com nós detectados.
- Envio de texto de até 120 caracteres.
- Encaminhamento por nós conectados com ID único e limite de oito saltos para reduzir loops.
- Interface de início/parada, contador de conexões e registro de atividade.
- Nenhuma API externa, servidor, conta, Wi-Fi ou permissão de internet.

## Limitações conhecidas

É um protótipo de comunicação BLE e encaminhamento inicial. Ainda precisa de validação em aparelhos reais. O BLE tem alcance variável; 100 metros por salto não é garantido. Android pode restringir varredura e conexões em segundo plano. A versão atual deve permanecer aberta e em primeiro plano durante os testes.

A implementação ainda não é um mensageiro seguro de produção: não tem criptografia ponta a ponta, identidade autenticada, confirmação de entrega, persistência nem controle avançado de congestionamento. Não use para informações sensíveis.

## Compilar

Abra o projeto no Android Studio com JDK 17 e Android SDK 35, sincronize o Gradle e execute em dois ou mais celulares Android que suportem BLE.

O workflow GitHub Actions em `.github/workflows/android-build.yml` tenta compilar o APK debug e publica o APK como artefato quando a compilação passa.

## Primeiro teste

1. Instale o mesmo APK em dois celulares.
2. Ative Bluetooth e conceda as permissões solicitadas.
3. Mantenha os dois aplicativos abertos.
4. Toque em **LIGAR REDE** nos dois aparelhos.
5. Aguarde a conexão aparecer no contador.
6. Envie uma mensagem de um aparelho para o outro.

O teste de três aparelhos verifica a retransmissão multi-hop: A envia, B recebe e encaminha, C recebe. O resultado depende das conexões BLE que cada modelo Android conseguir manter.
