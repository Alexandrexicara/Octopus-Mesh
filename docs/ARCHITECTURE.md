# Arquitetura do Octopus Mesh

## 1. Visão geral
O Octopus Mesh pretende formar uma rede oportunista entre celulares Android. Cada aparelho pode ser origem, destino e retransmissor de mensagens.

Exemplo: A alcança B; B alcança C. A mensagem de A é recebida por B e encaminhada a C. A resposta usa o caminho inverso quando disponível ou é encaminhada novamente pela rede.

## 2. Transporte local
A primeira implementação usa Google Nearby Connections, que combina Bluetooth, BLE e Wi-Fi para descobrir aparelhos próximos e trocar dados sem internet. A API cuida do transporte e da conexão entre dois aparelhos; ela não cria sozinha uma rede multi-hop. O encaminhamento entre vários aparelhos será responsabilidade do protocolo do Octopus.

Documentação: https://developers.google.com/nearby/connections/overview

Alternativa: Android Wi-Fi Direct. Pode oferecer conexões P2P diretas, mas exige gestão específica de grupos e compatibilidade dos aparelhos.

## 3. Protocolo de retransmissão
Cada mensagem deverá carregar:
- messageId: UUID global para deduplicação.
- originId: identificador pseudônimo do aparelho de origem.
- destinationId: aparelho destinatário ou identificador de grupo.
- createdAt: data/hora de criação.
- hopLimit: limite máximo de retransmissões.
- hopCount: número de saltos já percorridos.
- payload: conteúdo da mensagem.
- signature: autenticação/integração criptográfica futura.

Regras:
1. Validar tamanho e formato do pacote.
2. Descartar mensagens cujo messageId já foi visto.
3. Descartar mensagens com hopLimit esgotado.
4. Entregar localmente quando o aparelho for o destinatário.
5. Caso contrário, guardar temporariamente e encaminhar aos vizinhos elegíveis.
6. Expirar mensagens antigas e limitar memória/bateria.

## 4. Segurança e privacidade
- Conexões Nearby são criptografadas no transporte, mas isso não substitui criptografia ponta a ponta entre origem e destino.
- Exigir confirmação explícita para conexões.
- Não transmitir CPF, localização ou dados pessoais desnecessários.
- Próxima etapa: identidade por chaves públicas, assinatura de mensagens e criptografia ponta a ponta.
- Implementar limites anti-spam, tamanho máximo de mensagem e proteção contra loops.

## 5. Limitações importantes
- 100 metros por salto é uma meta de teste, não garantia. O alcance varia por modelo de celular, antenas, interferência, obstáculos e ambiente.
- Android pode limitar descoberta e execução em segundo plano por economia de bateria e permissões.
- Uma rede multi-hop estável exige que o app permaneça ativo ou use mecanismos de foreground service devidamente autorizados.
- Para longas distâncias e melhor previsibilidade, avaliar módulos LoRa dedicados. Um celular comum não vira rádio LoRa apenas por instalar o aplicativo.
- A disponibilidade do Google Play Services é necessária para Nearby Connections.

## 6. Marcos
1. Base Android: projeto abre, instala e apresenta tela inicial.
2. Ligação local: dois aparelhos descobrem, aceitam e trocam mensagens sem internet.
3. Protocolo mesh: IDs, TTL, deduplicação, fila e encaminhamento multi-hop.
4. Persistência: Room, histórico e mensagens pendentes.
5. Robustez: reconexão, bateria, permissões, execução em primeiro plano.
6. Segurança: identidade, criptografia ponta a ponta, anti-spam.
7. Testes de campo: 2, 3 e mais aparelhos em espaço aberto; registrar distância e taxa de entrega.
8. LoRa opcional: avaliar hardware, firmware e integração Bluetooth/USB.

## 7. Backend
Não é necessário para a comunicação local básica. Se futuramente houver cadastro, diretório de usuários, atualizações ou sincronização pela internet, podemos adicionar uma API Node.js e PostgreSQL. Não adicionar dependências pagas até existir uma necessidade comprovada.

## 8. NVIDIA / IA
NVIDIA NIM oferece APIs/microserviços de inferência de IA. Isso pode ser útil para recursos inteligentes futuros, mas não aumenta alcance, não descobre aparelhos e não retransmite pacotes de rádio. Portanto, não faz parte do núcleo de comunicação.
