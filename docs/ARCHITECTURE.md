# Arquitetura do Octopus Mesh

## Objetivo

Criar uma rede de comunicação entre celulares Android, usando exclusivamente os rádios já integrados nos aparelhos, sem internet, roteador, servidor ou rádio externo.

## Transporte escolhido nesta etapa: Bluetooth Low Energy

O BLE é usado como rádio local para descoberta e, na próxima etapa, conexão direta entre aparelhos. Não é internet e não exige roteador. Seu alcance varia muito por aparelho e ambiente; 100 metros é apenas uma hipótese de teste em campo aberto, nunca uma promessa.

O projeto não usa Google Nearby Connections porque essa biblioteca pode selecionar mais de um transporte de rádio, inclusive Wi-Fi. Para respeitar o requisito do projeto, a primeira implementação usa as APIs BLE nativas do Android.

## Estado implementado (0.2.0)

- Anúncio BLE de um UUID de serviço Octopus.
- Busca BLE por outros aparelhos que anunciam o mesmo UUID.
- Contagem de nós detectados na tela.
- Início/parada manual da descoberta.
- Sem permissão de internet, sem Wi-Fi e sem dependência de API externa.

## Próximas etapas obrigatórias

1. Implementar servidor GATT e cliente GATT para conexão entre dois celulares.
2. Definir característica de escrita/notificação para troca de pacotes.
3. Implementar envelope de mensagem: UUID, origem, destino/grupo, timestamp, TTL/hopLimit e payload.
4. Deduplicação por UUID e armazenamento temporário para retransmissão.
5. Implementar multi-hop A → B → C e caminho de retorno.
6. Adicionar Room para histórico e fila offline.
7. Adicionar criptografia ponta a ponta, identidade por chave e proteção anti-spam.
8. Criar serviço em primeiro plano para manter a rede ativa com consentimento explícito.
9. Testar em vários modelos reais e medir alcance, consumo e taxa de entrega.

## Limitações

- Um app não consegue alterar a potência de rádio além dos limites permitidos pelo hardware e sistema.
- Android restringe varredura e execução em segundo plano; manter o app aberto é necessário para o primeiro teste.
- BLE não oferece por si só uma malha multi-hop automática. O encaminhamento precisa ser implementado na aplicação.
- Voz em tempo real exige largura de banda e latência maiores do que mensagens de texto; não faz parte desta primeira fase.
- Celular comum não tem rádio LoRa. Não será exigido hardware externo para o objetivo atual.

## NVIDIA / IA

IA não aumenta alcance de rádio nem substitui o enlace físico. Nenhuma API NVIDIA é necessária para a comunicação mesh.
