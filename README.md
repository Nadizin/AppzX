<a id="readme-top"></a>

[![Stargazers][stars-shield]][stars-url]
[![Issues][issues-shield]][issues-url]
[![License][license-shield]][license-url]
[![Release][release-shield]][release-url]

<br />
<div align="center">
  <a href="https://github.com/Nadizin/AppzX">
    <img src="assets/logo.svg" alt="Logo AppzX" width="84" height="84">
  </a>

  <h3 align="center">AppzX</h3>

  <p align="center">
    Organizador de aplicativos Android para ver tudo o que está instalado, separar bloatware e abrir as configurações do app com um toque.
    <br />
    <a href="https://github.com/Nadizin/AppzX/releases/latest"><strong>Baixar APK (Releases) »</strong></a>
    <br />
    <br />
    <a href="https://github.com/Nadizin/AppzX/issues/new?labels=bug">Reportar Bug</a>
    &middot;
    <a href="https://github.com/Nadizin/AppzX/issues/new?labels=enhancement">Sugerir Melhoria</a>
  </p>
</div>

<details>
  <summary>Índice</summary>
  <ol>
    <li>
      <a href="#sobre-o-projeto">Sobre o Projeto</a>
      <ul>
        <li><a href="#feito-com">Feito Com</a></li>
      </ul>
    </li>
    <li>
      <a href="#comecando">Começando</a>
      <ul>
        <li><a href="#pre-requisitos">Pré-requisitos</a></li>
        <li><a href="#instalacao">Instalação</a></li>
      </ul>
    </li>
    <li><a href="#uso">Uso</a></li>
    <li><a href="#estrutura-do-projeto">Estrutura do Projeto</a></li>
    <li><a href="#licenca">Licença</a></li>
    <li><a href="#contato">Contato</a></li>
  </ol>
</details>

## Sobre o Projeto

[![Preview da interface do AppzX][product-screenshot]](https://github.com/Nadizin/AppzX)

Celulares Android costumam vir cheios de aplicativos pré-instalados, serviços rodando em segundo plano e outros apps que ficam esquecidos com o tempo. O AppzX junta essa lista em uma tela escura e direta, mostra um gráfico com a distribuição dos pacotes e ajuda você a decidir o que vale manter ou remover do aparelho.

As categorias foram mantidas enxutas de propósito. Todo aplicativo cai em uma de três listas: Usuário (instalados manualmente), Bloatware (pacotes promocionais, serviços pré-instalados da Meta, apps de operadoras e instaladores de fabricantes como Samsung, Xiaomi, Motorola, Oppo, Huawei e Vivo) ou Sistema (componentes essenciais do Android). Se quiser limpar a visualização, basta ativar a opção que oculta os apps do sistema.

Ao tocar em qualquer item, o aplicativo abre um painel com versão, tamanho do APK, data de instalação, última atualização, origem e status. No rodapé desse painel fica um botão grande que leva direto para a tela de informações do app no Android, onde você pode desinstalar, desativar ou revisar permissões.

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

### Feito Com

* [![Kotlin][Kotlin-badge]][Kotlin-url]
* [![Jetpack Compose][Compose-badge]][Compose-url]
* [![Material 3][Material3-badge]][Material3-url]
* [![Android][Android-badge]][Android-url]

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

## Começando

### Pré-requisitos

Para instalar o app pronto, basta um celular com Android 7.0 (API 24) ou superior.

Para compilar a partir do código-fonte:
* Android Studio (Koala, Ladybug ou mais recente)
* JDK 17
* Android SDK 35

### Instalação

#### Pelo APK pronto

1. Abra a página de [Releases do AppzX](https://github.com/Nadizin/AppzX/releases/latest).
2. Baixe o arquivo `AppzX-v1.1.0.apk` no celular.
3. Toque no arquivo baixado e permita a instalação de fontes desconhecidas caso o Android peça.

#### Compilando pelo código

1. Clone o repositório:
   ```sh
   git clone https://github.com/Nadizin/AppzX.git
   ```
2. Abra a pasta no Android Studio e aguarde o sync do Gradle.
3. Rode no emulador ou aparelho conectado, ou use **Build → Build APK(s)**.

Se preferir pela linha de comando com Gradle 8.11.1 e Android SDK configurados:

```sh
gradle testDebugUnitTest
gradle assembleRelease
```

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

## Uso

Na tela inicial, o gráfico donut no topo exibe o total de apps visíveis e a fatia de cada categoria. Tocar em uma legenda ou nos chips de filtro restringe a lista para aquela categoria.

Use o campo de busca para filtrar por nome ou pacote (como `com.facebook.system`), e o menu no canto superior direito para ordenar por nome (A–Z), maior tamanho de APK ou atualização mais recente. Quando quiser focar só no que pode ser revisado, ative a chave "Ocultar apps do sistema" que o gráfico é recalculado na hora.

### Exportação de lista

Toque no ícone de download na barra superior (ou no atalho **Exportar** acima da lista) para escolher o escopo (lista atual, todos, usuário, bloatware, sistema ou categorias personalizadas) e um dos 7 formatos:

* **Texto simples (`.txt`)**: resumo legível para notas e mensagens.
* **Documento PDF (`.pdf`)**: relatório visual em A4 com tema claro (impressão) ou escuro (AppzX), cartões por app, contagem por categoria e numeração de páginas.
* **Markdown (`.md`)**: lista ou tabela pronta para Notion, Obsidian e GitHub.
* **Planilha CSV (`.csv`)**: delimitador `,` ou `;` com suporte opcional a UTF-8 BOM para Excel e Google Sheets.
* **JSON estruturado (`.json`)**: formatado ou compacto, com metadados ou apenas o array de apps.
* **Só pacotes (`.txt`)**: um `packageName` por linha.
* **Script ADB (`.sh`)**: comandos `pm uninstall --user 0` ou `pm disable-user --user 0` prontos para revisão no computador.

Na seção **Configuração avançada da exportação**, você pode selecionar exatamente quais campos incluir, alterar a ordenação, agrupar por categoria, filtrar apps desativados/sem ícone e ver uma prévia ao vivo. O envio pode ser feito de 4 maneiras: **Salvar arquivo** (seletor do sistema), **Compartilhar arquivo** (anexo via `FileProvider`), **Enviar texto** (com fallback automático para arquivo em listas grandes) ou **Copiar** para a área de transferência.

### Configurações avançadas

Toque no ícone de ajustes na barra superior para configurar:

* **Visualização e filtros**: ocultar apps do sistema por padrão, mostrar apenas apps abríveis, mostrar apenas desativados, exibir metadados extras na lista, modo compacto e ordenação padrão.
* **Detecção de bloatware**: ativar/desativar heurísticas de partições OEM e parceiros pré-instalados, além de cadastrar regras extras de bloatware e lista de exceções (com suporte a prefixo `*`, ex.: `com.exemplo.*`).
* **Padrões de exportação**: formato inicial, delimitador CSV, modo ADB e inclusão de cabeçalho.

A permissão `QUERY_ALL_PACKAGES` é declarada no manifesto porque o Android 11+ exige essa autorização para listar todos os pacotes instalados. Nenhum dado sai do aparelho.

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

## Estrutura do Projeto

```text
├── .github/workflows/android-release.yml  # Testes unitários, build do APK e release
├── assets/
│   ├── logo.svg                           # Logo usada no README
│   └── screenshots.png                    # Preview da interface (dados de exemplo)
├── app/
│   ├── build.gradle.kts                   # Config do módulo Android (Compose, SDK 35)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/appzx/manager/
│       │   │   ├── MainActivity.kt
│       │   │   ├── data/                  # Modelos, configurações avançadas, exportador, PackageManager e detector de bloatware
│       │   │   └── ui/                    # ViewModel, helpers de exportação/FileProvider, tela principal, tema e componentes Compose
│       │   └── res/                       # Ícone adaptativo, file_paths, cores, strings e tema base
│       └── test/java/com/appzx/manager/   # Testes unitários do detector de bloatware e do exportador
├── gradle/libs.versions.toml              # Catálogo de versões das dependências
└── LICENSE
```

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

## Licença

Distribuído sob a licença MIT. Veja o arquivo [LICENSE](LICENSE) para mais detalhes.

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

## Contato

Nadizin - [@Nadizin](https://github.com/Nadizin)

Link do projeto: [https://github.com/Nadizin/AppzX](https://github.com/Nadizin/AppzX)

<p align="right">(<a href="#readme-top">voltar ao topo</a>)</p>

<!-- MARKDOWN LINKS & IMAGES -->
[stars-shield]: https://img.shields.io/github/stars/Nadizin/AppzX.svg?style=for-the-badge
[stars-url]: https://github.com/Nadizin/AppzX/stargazers
[issues-shield]: https://img.shields.io/github/issues/Nadizin/AppzX.svg?style=for-the-badge
[issues-url]: https://github.com/Nadizin/AppzX/issues
[license-shield]: https://img.shields.io/github/license/Nadizin/AppzX.svg?style=for-the-badge
[license-url]: https://github.com/Nadizin/AppzX/blob/main/LICENSE
[release-shield]: https://img.shields.io/github/v/release/Nadizin/AppzX.svg?style=for-the-badge
[release-url]: https://github.com/Nadizin/AppzX/releases/latest
[product-screenshot]: assets/screenshots.png
[Kotlin-badge]: https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white
[Kotlin-url]: https://kotlinlang.org/
[Compose-badge]: https://img.shields.io/badge/Jetpack_Compose-BOM_2024.12.01-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white
[Compose-url]: https://developer.android.com/compose
[Material3-badge]: https://img.shields.io/badge/Material_3-Dark_UI-6C63FF?style=for-the-badge&logo=materialdesign&logoColor=white
[Material3-url]: https://m3.material.io/
[Android-badge]: https://img.shields.io/badge/Android-API_24+-3DDC84?style=for-the-badge&logo=android&logoColor=white
[Android-url]: https://developer.android.com/
