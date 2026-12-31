# Arquitetura do Octopus Mesh

## Objetivo

Comunicação local entre celulares Android usando o rádio já integrado no aparelho. Não depende de internet, Wi-Fi, roteador, servidor ou rádio externo.

## Transporte BLE

A versão atual usa Bluetooth Low Energy nativo do Android:
- Cada celular anuncia um serviço BLE Octopus.
- Cada celular procura anúncios do mesmo serviço.
- Ao encontrar outro nó, tenta abrir uma conexão GATT.
- A característica GATT transporta mensagens e notificações.
- O celular atua como central e periférico BLE, permitindo receber e encaminhar dados.

BLE é rádio de curto alcance. O alcance depende do hardware, antena, orientação, interferência e obstáculos. 100 metros por salto é uma meta experimental, não uma garantia.

## Protocolo atual

Pacote JSON:
- id: UUID para deduplicação local.
- from: identificador aleatório da instalação.
- text: mensagem.
- hops: número de saltos.

O limite atual é de oito saltos. Cada nó mantém um conjunto de IDs já vistos, entrega a mensagem à interface e encaminha aos outros enlaces GATT disponíveis.

## Limitações e segurança

- O primeiro protótipo exige aplicativo aberto e permissões Bluetooth.
- O encaminhamento atual é experimental; conexões simultâneas, colisões, perda de pacotes e controle de congestionamento precisam ser validados.
- Não há criptografia ponta a ponta nem autenticação de identidade. Não enviar informações sensíveis.
- Não há confirmação confiável de entrega nem armazenamento para aparelhos offline.
- Não há promessa de alcance fixo.
- Voz em tempo real não faz parte da implementação atual.

## Próximos aprimoramentos técnicos

Após validar a comunicação real entre aparelhos:
1. reconexão e descoberta resilientes;
2. confirmação de entrega, filas e persistência;
3. identidade criptográfica e criptografia ponta a ponta;
4. serviço em primeiro plano com controles de bateria;
5. testes de alcance, estabilidade e retransmissão com vários modelos.
