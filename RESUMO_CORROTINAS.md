# Programação concorrente no Android: resumo aplicado ao app de livros

Resumo dos slides do Prof. Pedro (Aula 1: fundamentos; Aula 2: corrotinas), com exemplos do app `EstudosP2` (lista de livros com Room).

Exemplos da aula:
- `AndroidStudioProjects\Concurrent`: o app `SlowScreen` (Aula 1, main thread).
- `AndroidStudioProjects\ConcurrentKotlin\src\main\kotlin`: os programas de console citados nos slides (Aula 2). Veja a seção [Exemplos de aula](#exemplos-de-aula-projeto-concurrentkotlin).

---

## Aula 1: fundamentos

### Processos e threads
- **Processo:** cada app roda isolado, com memória e UID próprios. Todo processo nasce de um `fork()` do **Zygote**, que já traz o runtime (ART) carregado. O sistema pode matar processos em segundo plano para liberar memória.
- **Thread:** é quem executa o código dentro do processo. As threads **compartilham a heap** (objetos, listas), mas cada uma tem sua própria pilha. São caras: cerca de 1 MB de pilha cada, e as trocas de contexto são feitas pelo sistema operacional.
- **Concorrência ≠ paralelismo:**
  - Concorrência: tarefas intercaladas, mesmo em um único núcleo.
  - Paralelismo: tarefas ao mesmo tempo, em núcleos diferentes.
- **Condição de corrida:** `counter++` tem três passos (ler, somar, gravar). Duas threads podem ler o mesmo valor, e um incremento se perde. Soluções: `AtomicInteger`, `Mutex` ou deixar o estado em **uma só thread**.

**No app:** `saveBook` calcula `nextId = maior id + 1` dentro de `Dispatchers.IO`. Dois salvamentos simultâneos podem gerar o mesmo ID, e o segundo `insert` falha. Para evitar, deixe o banco gerar o ID (`@PrimaryKey(autoGenerate = true)`) ou rode tudo na main, uma operação por vez.

### A main thread
- Cuida do ciclo de vida (`onCreate`...), dos toques, do desenho dos frames e de **todo o Compose** (composição, `onClick`, `LaunchedEffect`).
- Funciona com `Looper` + `MessageQueue`: uma fila e um trabalhador. Se uma mensagem demora, todas as outras esperam.
- Tem **16,6 ms por frame** a 60 Hz (8,3 ms a 120 Hz):
  - passou disso: **jank**;
  - evento de entrada sem resposta por 5 s: **ANR**;
  - rede na main: `NetworkOnMainThreadException`;
  - em debug, o `StrictMode` avisa sobre disco ou rede na main.
- **Regra de ouro:**
  - **na main**, só UI e trabalho curto;
  - **fora da main**, rede, disco, **banco de dados** e cálculo pesado;
  - **e só a main pode mexer na UI.** Em Views, mexer de outra thread gera `CalledFromWrongThreadException`.

**No app:** o primeiro crash foi exatamente isso. `getBooks()` rodava na main, e o Room bloqueou:

```
IllegalStateException: Cannot access database on the main thread since it may potentially lock the UI...
```

**No exemplo `SlowScreen` (projeto `Concurrent`):**
- `Thread.sleep(6_000)` no `onClick` trava a tela, e o texto "Downloading..." nunca aparece.
- Movendo o `sleep` para `Thread { }`, a espera sai da main. Mas `view.requestLayout()` mexe numa View fora da main e gera uma exceção.
- `status = "Finished"` fora da main funciona, porque o estado do Compose é seguro entre threads. Pelo mesmo motivo, atualizar um `StateFlow` (`_bookList.value = ...`) dentro de `Dispatchers.IO` também funciona.

### Como era antes (curiosidade)
- **`Thread` + `runOnUiThread`** (ou `view.post`, `Handler(Looper.getMainLooper()).post`):
  - cria uma thread nova por chamada;
  - não tem cancelamento;
  - a lambda segura a Activity e vaza memória.
- **`AsyncTask`:** `onPreExecute` (main) → `doInBackground` (pool de threads) → `onPostExecute` (main). Foi **descontinuado no Android 11 (API 30)** por:
  - vazar memória;
  - perder o resultado ao girar a tela;
  - ter um `cancel()` frágil;
  - ter comportamento diferente em cada versão.
- Linha do tempo:
  - 2008: `Thread`/`Handler`;
  - 2009: `AsyncTask`;
  - 2014: RxJava;
  - 2018: corrotinas estáveis;
  - 2019: `viewModelScope`;
  - 2020: `AsyncTask` descontinuado.
- **Recomendação atual: Kotlin Coroutines.**

---

## Aula 2: corrotinas

### Corrotina e `suspend`
- Uma corrotina **suspende sem bloquear a thread**. Enquanto ela espera, a thread atende outras tarefas.

| | Thread | Corrotina |
|---|---|---|
| Quem gerencia | Sistema operacional | Biblioteca `kotlinx.coroutines` |
| Custo | ~1 MB de pilha | Alguns objetos na heap |
| Quantas cabem | Centenas | Centenas de milhares |
| Como espera | Bloqueia (`Thread.sleep`) | Suspende (`delay`) |
| Cancelamento | Manual | Embutido e estruturado |

- `suspend` marca onde a função pode pausar. Ela só pode ser chamada de outra função `suspend` ou de dentro de uma corrotina.
- O código fica sequencial, sem o "callback hell".

### Builders
| Builder | Retorna | Use quando |
|---|---|---|
| `launch { }` | `Job` | Disparar uma tarefa sem resultado (salvar, remover) |
| `async { }` + `await()` | `Deferred<T>` | Precisar de um resultado, ou rodar várias tarefas em paralelo |
| `runBlocking { }` | `T` (bloqueando a thread) | Testes e `main()` de console. **Nunca na UI** |

```kotlin
viewModelScope.launch {
    val weather = async { repo.weather() }
    val news = async { repo.news() }
    show(weather.await(), news.await())  // o tempo total é o da mais lenta
}
```

**No app:** `saveBook` e `removeBook` usam `launch`, porque não precisam de resultado. `async` só faria sentido com duas buscas independentes.

### Dispatchers
| Dispatcher | Threads | Para quê | No app |
|---|---|---|---|
| `Main` | 1 (a main) | UI, estado e chamadas a funções `suspend` main-safe (Room/Retrofit) | Atualizar `_currentBook` e `_showOnlyRead` |
| `IO` | Até 64 | Esperar entrada e saída: rede, arquivos, **banco sem `suspend`** | O DAO bloqueante atual |
| `Default` | Nº de núcleos (mín. 2) | CPU: ordenar, filtrar, processar imagens, JSON grande | Ordenar ou filtrar listas enormes |
| `Unconfined` | Sem thread fixa | Casos especiais. **Evite no app** | — |

**`withContext`** troca de dispatcher e volta sozinho. Isso é **main-safety**: a função `suspend` escolhe a própria thread, e quem chama não precisa se preocupar.

```kotlin
suspend fun load(): List<News> = withContext(Dispatchers.IO) { api.fetchBlocking() }
```

### `CoroutineContext` e `Job`
- O contexto é a "mochila" da corrotina: `Job` + `Dispatcher` + `CoroutineName` + `CoroutineExceptionHandler`.
- Funciona como um mapa por tipo. Ao juntar com `+`, o elemento da direita substitui o do mesmo tipo: `Main + Name("a") + IO = IO + Name("a")`.
- **Contexto do filho** = contexto do pai + argumentos do builder + um `Job` novo, filho do `Job` do pai.
- **Estados do `Job`:** New → Active → Completed; ou Active → Cancelling → Cancelled.
- Na árvore de `Job`s:
  - o pai espera os filhos;
  - cancelar o pai cancela os filhos;
  - um filho que falha cancela o pai e os irmãos, **exceto** sob `SupervisorJob`.

**No app:** `viewModelScope.launch(Dispatchers.IO)` herda `SupervisorJob + Main.immediate` do escopo e troca só o dispatcher. Sem `IO` (e sem `suspend` no DAO), o `launch` rodava em `Main.immediate`, que foi o que apareceu no Logcat.

### Scopes e concorrência estruturada
| Escopo | Vive até |
|---|---|
| `GlobalScope` | O processo morrer. **Não tem dono: evite** (`@DelicateCoroutinesApi`) |
| `viewModelScope` | `onCleared()`. Continua existindo quando a tela gira |
| `lifecycleScope` | A Activity ou Fragment ser destruída |
| `LaunchedEffect(chave)` | O composable sair da composição ou a chave mudar |

- **Três garantias:**
  - nada vaza;
  - o pai espera os filhos;
  - erros sobem para o pai.
- `coroutineScope { }`: tudo ou nada. Um filho falhou, e os irmãos são cancelados.
- `supervisorScope { }`: cada um por si.
- **O cancelamento é cooperativo:**
  - `cancel()` só pede para parar;
  - as funções `suspend` da biblioteca (`delay`, `withContext`, Room, Retrofit) verificam sozinhas;
  - laços de CPU precisam checar `isActive`, `ensureActive()` ou `yield()`;
  - **não engula a `CancellationException`**: relance-a;
  - a limpeza vai no `finally`.

```kotlin
try { download() }
catch (e: Exception) {
    if (e is CancellationException) throw e
    showError(e)
}
```

### Padrão final dos slides (ViewModel + StateFlow + Compose)
```kotlin
class NewsViewModel(private val repo: Repo) : ViewModel() {
    private val _state = MutableStateFlow<State>(State.Empty)
    val state: StateFlow<State> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {                 // Main.immediate
            _state.value = State.Loading
            _state.value = try {
                State.Success(repo.load())      // o repositório vai para IO lá dentro
            } catch (e: IOException) {
                State.Error(e.message)
            }
        }
    }
}

@Composable
fun NewsScreen(vm: NewsViewModel = viewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()  // coleta só com a tela visível
    LaunchedEffect(Unit) { vm.load() }                    // roda ao entrar na tela
    when (val e = state) {
        State.Loading -> CircularProgressIndicator()
        is State.Success -> ShowNews(e.items)
        is State.Error -> Button(onClick = { vm.load() }) { Text("Try again") }
        else -> Unit
    }
}
```

---

## Exemplos de aula (projeto `ConcurrentKotlin`)
São programas de console (Kotlin/JVM, `kotlinx-coroutines-core`). Não há main thread do Android, por isso usam `CoroutineScope(...)` criado na mão, `join()` e `runBlocking`. **No app Android, o equivalente é o `viewModelScope`.**

As saídas abaixo foram deduzidas do código, sem executar os programas. Os nomes de thread (`DefaultDispatcher-worker-N`) e os tempos exatos variam a cada execução.

### `Launch.kt`: `launch`, `Job` e cancelamento
```kotlin
fun main() {
    val coroutine = CoroutineScope(Dispatchers.Default).launch { println(getMessage()) } // delay(3000)
    // coroutine.join()
    println("Coroutine active: ${coroutine.isActive}") ...
    coroutine.cancel()
    println("Coroutine canceled: ${coroutine.isCancelled}") ...
}
```

**Saída esperada:**
```
BEFORE
Coroutine active: true
Coroutine completed: false
Coroutine canceled: false
AFTER
Coroutine active: false
Coroutine completed: false   (geralmente; o Job ainda está em "Cancelling")
Coroutine canceled: true
```

**O que observar:**
- **"Hello World" nunca aparece.** A corrotina é cancelada durante o `delay`.
- Mesmo sem o `cancel()`, a frase não aparece: o `main()` termina antes dos 3 s, e as threads do `Dispatchers.Default` não seguram o programa (são *daemon*).
- `launch` **retorna um `Job`**: o "controle remoto" da corrotina (`isActive`, `isCompleted`, `isCancelled`, `cancel()`, `join()`).
- **Pegadinha (Exemplo 2):** descomentar `coroutine.join()` **não compila**. `join()` é `suspend`, e esse `main()` não é. É preciso usar `suspend fun main()` ou `runBlocking`.
- Com `join()`, o programa espera os 3 s, imprime "Hello World" e o status fica `active=false, completed=true, canceled=false`. O `cancel()` depois não tem efeito.

### `Async.kt`: `async`/`await` em paralelo
```kotlin
val hello = coroutineScope.async { getHello() }  // delay(5000)
val world = coroutineScope.async { getWorld() }  // delay(500)
println("${hello.await()} ${world.await()}")
```

**Saída esperada:** `Hello World` depois de **~5 s**.

**O que observar:**
- As duas corrotinas rodam **em paralelo**. O tempo total é o da mais lenta (5 s), não a soma (5,5 s).
- `async` retorna um `Deferred<T>`, e `await()` **suspende** até o resultado ficar pronto.
- A ordem do texto segue a ordem dos `await()`, não a ordem em que as tarefas terminam: `world` termina primeiro, mas sai depois.
- **Pegadinha:** `async { getHello() }.await()` seguido de `async { getWorld() }.await()` (com `await` logo após cada `async`) fica **sequencial**: 5,5 s.

### `Dispatchers.kt`: trocar de dispatcher com `withContext`
```kotlin
CoroutineScope(Dispatchers.IO).launch {
    println(dispatcher + thread)                 // Before
    withContext(Dispatchers.Default) { ... }     // Inside
    println(dispatcher + thread)                 // After
}.join()
```

**Saída esperada:**
```
Before
Dispatcher: Dispatchers.IO
Running from thread DefaultDispatcher-worker-1
Inside
Dispatcher: Dispatchers.Default
Running from thread DefaultDispatcher-worker-1   (pode ser outro número)
After
Dispatcher: Dispatchers.IO
Running from thread DefaultDispatcher-worker-3   (pode ser outro número)
```

**O que observar:**
- `withContext` **troca de dispatcher e volta sozinho** ao terminar o bloco.
- **`IO` e `Default` compartilham o mesmo pool de threads** (`DefaultDispatcher-worker-N`). O que muda é o **limite**: até 64 threads no `IO` e o número de núcleos no `Default`.
- O dispatcher **não garante a mesma thread**. A corrotina pode voltar em outra thread, só que do mesmo dispatcher.
- **Exemplo 2 (trocar por `Unconfined`):** o bloco interno roda na thread que já estava em uso e imprime `Dispatchers.Unconfined`. Ele não tem thread fixa, por isso é para casos especiais.

### `CoroutineContext.kt`: o contexto como mapa por tipo
```kotlin
var myCoroutineContext = Dispatchers.Default + Job() + CoroutineName("MyCoroutineContext")
CoroutineScope(myCoroutineContext).launch { ... }   // coroutine1
myCoroutineContext += Dispatchers.IO                 // troca só o dispatcher
CoroutineScope(myCoroutineContext).launch { ... }   // coroutine2
```

**Saída esperada:**
- `coroutine1`: `Dispatchers: Dispatchers.Default`, `Name: CoroutineName(MyCoroutineContext)`.
- `coroutine2`: `Dispatchers: Dispatchers.IO`, com o mesmo `Name`.

**O que observar:**
- O contexto é formado com `+`. Uma chave repetida (aqui, o dispatcher) é **substituída pelo valor da direita**, e o resto (nome, `Job`) fica.
- O `Job()` do contexto **não é** o `Job` da corrotina. `launch` cria um `Job` **novo, filho** daquele. Por isso, `Job created: ...` (um `JobImpl`) é diferente de `Job coroutine 1: ...` (um `StandaloneCoroutine`).
- `coroutineContext.job` e `coroutineContext[Job]` são a mesma coisa: o acesso é **por tipo**, como em um mapa.

### `ContextHeritage.kt`: herança de contexto
```kotlin
CoroutineScope(Dispatchers.IO + CoroutineName("CoroutineFamily")).launch {
    // upper
    launch { /* lower: herda IO + nome; Job novo, filho do upper */ }
    withContext(Dispatchers.Default) { /* upper: troca só o dispatcher; o nome fica */ }
}.join()
```

**O que observar:**
- O filho (`lower`) imprime `CoroutineName(CoroutineFamily)` e `Dispatchers.IO`. Ele herda tudo, **menos o `Job`**: recebe um novo, filho do `Job` do pai.
- Dentro de `withContext(Dispatchers.Default)`, o nome continua o mesmo e só o dispatcher muda.
- A ordem entre as linhas do `lower` e as do `withContext` **pode variar**, porque rodam em paralelo em threads do pool.
- O `join()` do pai só termina depois que o filho termina: **o pai espera os filhos**.

Fórmula: **contexto do filho = contexto do pai + argumentos do builder + `Job` novo (filho do pai)**.

### `CoroutineScopeVsSupervisorScope.kt`: cancelamento e falhas
A função `task(name, ms)` faz `delay(ms)` e imprime "completed", ou captura a `CancellationException`, imprime "canceled" e **relança a exceção** (nunca engula o cancelamento).

**Saída esperada** (tempos aproximados):
```
--- 1) Cancel a child ---
[300 ms] B.cancel() executed
[300 ms] B canceled
[1000 ms] A completed
[1000 ms] C completed
--- 2) coroutineScope ---
[300 ms] A canceled
[300 ms] C canceled
[300 ms] Upper received the error: B failed
--- 3) supervisorScope ---
[300 ms] handler got: B failed
[1000 ms] A completed
[1000 ms] C completed
[1000 ms] Upper completed
```

| Caso | O que acontece | Lição |
|---|---|---|
| 1) `b.cancel()` | Só B para. A e C terminam | Cancelar um filho não afeta os irmãos nem o pai |
| 2) `coroutineScope` + falha em B | A e C são **cancelados**, e o erro **sobe** para o `try/catch` do pai. "Upper completed" **não** aparece | Tudo ou nada |
| 3) `supervisorScope` + falha em B | A e C **terminam normalmente**, e o pai continua. O erro vai para o `CoroutineExceptionHandler` | Cada um por si |

**Detalhes:**
- No caso 1, "B.cancel() executed" costuma sair **antes** de "B canceled". O `cancel()` só **pede** para parar (o cancelamento é cooperativo), e B trata o pedido logo depois, na mesma thread do `runBlocking`.
- No caso 2, "Upper received the error" só aparece depois que A e C terminam de cancelar, porque o `coroutineScope` espera os filhos.
- O `viewModelScope` usa `SupervisorJob`: uma corrotina que falha **não** cancela as outras do ViewModel.

---

## Bugs do app explicados pelos slides
| Bug | Conceito |
|---|---|
| Crash ao abrir (`Cannot access database on the main thread`) | Regra de ouro: banco fora da main |
| `viewModelScope.launch` sem `IO` ainda quebrava | O `viewModelScope` usa `Main.immediate` por padrão |
| "New Book" abria o livro anterior | `launch(IO)` para atualizar estado: a troca acontecia **depois** da navegação. Atualizar estado é trabalho curto e fica na main, sem corrotina |
| Filtro de lidos vazio | Uma segunda lista não era atualizada. Melhor derivar do `bookList` na hora de exibir |
| Possível ID duplicado | Condição de corrida (`nextId` calculado em paralelo) |

---

## Como aplicar no app (padrão recomendado)

**1. DAO com `suspend`.** O Room executa as consultas fora da main sozinho:
```kotlin
@Dao
interface BookDao {
    @Query("SELECT * FROM book") suspend fun getBooks(): List<Book>
    @Insert suspend fun addBook(book: Book)
    @Update suspend fun updateBook(book: Book)
    @Delete suspend fun removeBook(book: Book)
}
```

**2. Repositório `suspend`:** `suspend fun getBooks() = bookDao.getBooks()`, e o mesmo nas outras funções.

**3. ViewModel sem `Dispatchers.IO`.** Tudo roda na main, uma operação por vez, e só a parte do banco suspende:
```kotlin
fun saveBook(book: Book) {
    viewModelScope.launch {
        if (book.id == INVALID_BOOK_ID) {
            val newBook = book.copy(id = (_bookList.value.maxOfOrNull { it.id } ?: 0) + 1)
            _bookList.update { it + newBook }
            BookRepository.addBook(newBook)
        } else {
            _bookList.update { list -> list.map { if (it.id == book.id) book else it } }
            BookRepository.updateBook(book)
        }
    }
}

fun toggleShowOnlyRead() { _showOnlyRead.update { !it } }          // trabalho curto: sem corrotina
fun updateCurrentBookAndOperation(book: Book, operation: Operation) {
    _currentBook.value = book                                       // sem corrotina
    _currentOperation.value = operation
}
```

**Alternativa equivalente:** manter o DAO sem `suspend` e usar `viewModelScope.launch(Dispatchers.IO)` **só nas funções que acessam o banco**.

**4. Opcional: `Flow` do Room.** A lista se atualiza sozinha:
```kotlin
@Query("SELECT * FROM book") fun getBooks(): Flow<List<Book>>   // sem suspend

val bookList: StateFlow<List<Book>> = BookRepository.getBooks()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
```

---

## Resumo para a prova
1. Banco, rede e disco **nunca** na main. Atualizar estado e UI fica **na** main.
2. Coloque `suspend` no DAO e use `viewModelScope.launch { }` no ViewModel. `Dispatchers.IO` só para código bloqueante.
3. Use `launch` para tarefas sem resultado, `async`/`await` para resultados ou paralelismo, e nunca `runBlocking` na UI.
4. Use `Main` para UI, `IO` para entrada e saída, e `Default` para CPU. `withContext` troca de dispatcher e volta.
5. Toda corrotina tem um dono: `viewModelScope`, `lifecycleScope` ou `LaunchedEffect`. Evite o `GlobalScope`.
6. O cancelamento é cooperativo. Não engula a `CancellationException`.
