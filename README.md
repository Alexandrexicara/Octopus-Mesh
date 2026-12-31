# Octopus Mesh

Aplicativo Android experimental de comunicação local, sem internet e sem roteador, usando o rádio Bluetooth Low Energy (BLE) já integrado ao celular.

## Estado real da versão 0.2.0

- Projeto Android em Kotlin.
- Usa somente Bluetooth LE para descoberta inicial; não usa Wi-Fi, internet, servidor ou API externa.
- O aplicativo anuncia um identificador Octopus e procura outros aparelhos anunciando o mesmo serviço.
- A tela mostra a quantidade de nós Octopus detectados.
- **Ainda não envia mensagens entre aparelhos nem faz retransmissão multi-hop.** Essa é a próxima implementação, que exige estabelecer conexões GATT e implementar fila, TTL e deduplicação.

## Limites técnicos

BLE é rádio de curto alcance. Em condições favoráveis alguns aparelhos podem alcançar distâncias maiores, mas não há garantia de 100 metros por salto. O alcance real depende da potência e sensibilidade dos aparelhos, antenas, interferência e obstáculos. Uma rede com vários saltos pode ampliar a cobertura somente quando cada par de nós consegue estabelecer seu próprio enlace.

## Requisitos

- Android Studio
- JDK 17
- Android SDK 35
- Dois ou mais celulares Android com Bluetooth LE

## Teste inicial

1. Instale o mesmo APK em dois celulares.
2. Ative Bluetooth nos dois.
3. Abra o Octopus Mesh e conceda as permissões.
4. Toque em **Iniciar rede local** nos dois.
5. Observe se cada aparelho detecta o anúncio do outro.

Este teste valida apenas a descoberta BLE, não o envio de mensagens. O app deve permanecer aberto durante esta primeira prova.

Consulte `docs/ARCHITECTURE.md` para o plano técnico.
