# Guia para a P2: persistência com Room + corrotinas

Base: o projeto `PersistentContactList-Aula-2026-2`, que deve ser o modelo da prova com outro tema, e o app `EstudosP2` (livros), que já tem tudo implementado.

> **Os pesos abaixo são uma estimativa minha**, não do professor. Servem para priorizar o estudo. Os tópicos estão separados para que cada um possa valer pontos sozinho.

## O que o modelo já tem e o que falta

| Já pronto no modelo | Falta (provável enunciado) |
|---|---|
| `Contact` com `@Parcelize` e `INVALID_CONTACT_ID = -1` | `@Entity`, `@PrimaryKey`, `@ColumnInfo` |
| `ContactViewModel` em memória (`nextId++`) | `AndroidViewModel` + repositório + corrotinas |
| `ListScreen` com `onClick = {}` e "Edit"/"Remove" vazios | `onView`/`onEdit`/`onRemove` ligados ao ViewModel |
| `ContactScreen` sempre editável | Campos desabilitados na visualização (`Operation`) |
| `MainActivity` com `viewModel()` | `by viewModels()` e limpar o item atual em "New" |
| Gradle sem Room/KSP | Versões, bibliotecas e plugin KSP |

Os passos 1 a 8 (operações) e 1 a 8 (Room) do `app/Estudo.md` desse projeto são exatamente a ordem das duas aulas.

---

## Tópico 1: operações VIEW / EDIT / NEW (~15%)
- [ ] `enum class Operation { VIEW, NEW_OR_EDIT }` em `model`.
- [ ] No ViewModel: `_currentOperation` (`MutableStateFlow`) e `updateCurrentContactAndOperation(contact, operation)`, **sem corrotina**.
- [ ] `ListScreen` recebe `onViewContact`, `onEditContact` e `onRemoveContact`:
  - clique simples → view;
  - "Edit" → edit;
  - "Remove" → remove.
- [ ] `ListRoute` recebe `onNavigate`, atualiza o contato e a operação, e então navega.
- [ ] `MainNavHost` passa `onNavigate = { navHostController.navigate(Screen.Contact.route) }` para o `ListRoute`.
- [ ] `ContactRoute` coleta `currentOperation` com `collectAsStateWithLifecycle()` e passa para a tela.
- [ ] `ContactScreen`: `enabled = operation == Operation.NEW_OR_EDIT` em cada campo, e o botão "Save" só aparece nesse modo.
- [ ] **"New contact" na `MainActivity`:** chame `updateCurrentContactAndOperation(Contact(), Operation.NEW_OR_EDIT)` **antes** de navegar. Sem isso, a tela abre com o último contato (bug que já tivemos).

## Tópico 2: remover contato (~5–10%)
- [ ] `removeContact(contact)` no ViewModel: tira da lista local e chama o repositório.
- [ ] Ligar ao item "Remove" do `DropdownMenu` e fechar o menu (`expanded = false`).
- [ ] `onDismissRequest = { expanded = false }`. No app de livros estava `true`, e o menu não fechava.

## Tópico 3: configuração do Room no Gradle (~5–10%)
- [ ] `libs.versions.toml`:
  - `kspVersion = "2.3.9"` e `roomVersion = "2.8.5"`;
  - bibliotecas `room-runtime`, `room-compiler` e `room-ktx` (grupo **`androidx.room`**; no `Estudo.md` está escrito `androix`, que está errado);
  - plugin `devtools-ksp`.
- [ ] `build.gradle.kts` da raiz: `alias(libs.plugins.devtools.ksp) apply false`.
- [ ] `build.gradle.kts` do app: `alias(libs.plugins.devtools.ksp)`, `implementation(room.runtime)`, **`ksp(room.compiler)`** e `implementation(room.ktx)`.
- [ ] Sincronize o Gradle (Sync) antes de seguir.

## Tópico 4: camada de dados (~20%)
Pastas: `model/entity`, `model/dao`, `model/database` e `model/repository`.

```kotlin
@Parcelize
@Entity(tableName = "contact")
data class Contact(
    @PrimaryKey val id: Int = INVALID_CONTACT_ID,
    @ColumnInfo(name = "full_name") val name: String = "",
    @ColumnInfo(name = "address") val address: String = "",
    @ColumnInfo(name = "phone") val phone: String = "",
    @ColumnInfo(name = "email") val email: String = ""
) : Parcelable { companion object { const val INVALID_CONTACT_ID = -1 } }

@Dao
interface ContactDao {
    @Query("SELECT * FROM contact") suspend fun getContacts(): List<Contact>
    @Insert suspend fun addContact(contact: Contact)
    @Update suspend fun updateContact(contact: Contact)
    @Delete suspend fun removeContact(contact: Contact)
}

@Database(entities = [Contact::class], version = 1)
abstract class ContactDatabase : RoomDatabase() {
    abstract fun contactDao(): ContactDao
}

object ContactRepository {
    private lateinit var applicationContext: Context
    fun init(applicationContext: Context) { this.applicationContext = applicationContext }

    private val contactDao by lazy {
        Room.databaseBuilder(applicationContext, ContactDatabase::class.java, "contact_database")
            .build().contactDao()
    }

    suspend fun getContacts() = contactDao.getContacts()
    suspend fun addContact(contact: Contact) = contactDao.addContact(contact)
    suspend fun updateContact(contact: Contact) = contactDao.updateContact(contact)
    suspend fun removeContact(contact: Contact) = contactDao.removeContact(contact)
}
```

**Armadilhas:**
- Ao mudar a entidade depois de rodar o app (adicionar uma coluna, por exemplo), o app quebra com `Room cannot verify the data integrity`. Na prova, o mais rápido é **desinstalar o app** do emulador ou aumentar a `version`.
- O `@Query` usa o **nome da tabela** (`tableName`), não o da classe.

## Tópico 5: ViewModel ligado ao banco (~10–15%)
- [ ] `class ContactViewModel(application: Application) : AndroidViewModel(application)`.
- [ ] Declare os `StateFlow` **antes** do `init { }`, que roda na ordem do arquivo.
- [ ] `init { ContactRepository.init(application.applicationContext); loadContacts() }`.
- [ ] Na `MainActivity`: `val contactViewModel: ContactViewModel by viewModels()`. Com `viewModel()` sem factory, um `AndroidViewModel` também funciona, mas siga o que foi feito em aula.
- [ ] Ao salvar um contato novo, **use o objeto com o ID novo**: `addContact(newContact)`, não `addContact(contact)`. Esse foi o bug que salvava com ID `-1`.

```kotlin
private fun loadContacts() {
    viewModelScope.launch { _contactList.value = ContactRepository.getContacts() }
}

fun saveContact(contact: Contact) {
    viewModelScope.launch {
        if (contact.id == INVALID_CONTACT_ID) {
            val newContact = contact.copy(id = (_contactList.value.maxOfOrNull { it.id } ?: 0) + 1)
            _contactList.update { it + newContact }
            ContactRepository.addContact(newContact)
        } else {
            _contactList.update { list -> list.map { if (it.id == contact.id) contact else it } }
            ContactRepository.updateContact(contact)
        }
    }
}

fun removeContact(contact: Contact) {
    viewModelScope.launch {
        _contactList.update { list -> list.filterNot { it.id == contact.id } }
        ContactRepository.removeContact(contact)
    }
}
```

---

## Tópico 6: corrotinas (~25%) ⭐
O professor pode pedir corrotinas de dois jeitos: **dentro do app** (código) ou como **pergunta conceitual**. Abaixo, do mais provável ao menos provável.

### C1. Acesso ao banco fora da main thread (quase certo)
Enunciado provável: *"as operações de banco não podem rodar na thread principal"*. Há duas soluções; saiba as duas e **explique a escolha**:

| Opção | DAO | ViewModel |
|---|---|---|
| A (recomendada pelos slides) | `suspend fun` | `viewModelScope.launch { }` (Main) |
| B (bloqueante) | `fun` normal | `viewModelScope.launch(Dispatchers.IO) { }` |

- Só `viewModelScope.launch { }` com DAO bloqueante **quebra**, porque o padrão é `Main.immediate`.
- Na opção B, use `IO` **apenas** nas funções que acessam o banco.
- Saiba reconhecer a mensagem do crash: `Cannot access database on the main thread`.

### C2. Repositório main-safe com `withContext` (provável)
Enunciado provável: *"o repositório deve ser main-safe"* ou *"o ViewModel não deve conhecer dispatchers"*.
```kotlin
suspend fun getContacts(): List<Contact> = withContext(Dispatchers.IO) { contactDao.getContacts() }
```
Com DAO `suspend`, isso é redundante, mas não é errado. Com DAO bloqueante, é a forma correta.

### C3. Carregar a lista ao abrir o app (provável)
- `init { loadContacts() }` com `viewModelScope.launch`, **ou** `LaunchedEffect(Unit) { vm.loadContacts() }` no composable.
- Diferença: `init` roda uma vez por ViewModel e **continua valendo** quando a tela gira. `LaunchedEffect` roda ao entrar na composição e é cancelado ao sair.

### C4. Estado de carregamento (possível)
Enunciado provável: *"mostre um indicador enquanto os contatos carregam"* (às vezes com `delay` para simular demora).
```kotlin
private val _isLoading = MutableStateFlow(false)
val isLoading = _isLoading.asStateFlow()

private fun loadContacts() {
    viewModelScope.launch {
        _isLoading.value = true
        delay(2_000)                       // simulação pedida no enunciado: suspende, não bloqueia
        _contactList.value = ContactRepository.getContacts()
        _isLoading.value = false
    }
}
// na tela:
if (isLoading) CircularProgressIndicator() else ListScreen(...)
```
**Nunca use `Thread.sleep`** para simular, porque trava a main (jank/ANR). Use `delay`.

### C5. Corrigir a `SlowScreen` (possível, porque está no projeto `Concurrent`)
Enunciado provável: *"corrija a tela para não travar, usando corrotinas"*.
```kotlin
val scope = rememberCoroutineScope()
Button(onClick = {
    scope.launch {
        status = "Downloading..."
        delay(6_000)                  // ou withContext(Dispatchers.IO) { Thread.sleep(6_000) }
        status = "Finished"           // volta na main: pode mexer na UI
    }
}) { Text("Download") }
```
Explique por que a versão original falha:
- `Thread.sleep` na main: o texto "Downloading..." não aparece e, depois de 5 s, vem o ANR.
- `Thread { }` com `view.requestLayout()`: mexe numa View fora da main.

### C6. Tratamento de erro (possível)
```kotlin
viewModelScope.launch {
    try {
        ContactRepository.addContact(newContact)
    } catch (e: Exception) {
        if (e is CancellationException) throw e   // não engula o cancelamento
        _error.value = "Could not save the contact"
    }
}
```
Exemplo real: um `insert` com ID repetido gera `SQLiteConstraintException`.

### C7. `async`/`await` (menos provável no app)
Use só com duas buscas **independentes**, por exemplo a lista e uma contagem:
```kotlin
@Query("SELECT COUNT(*) FROM contact") suspend fun count(): Int

viewModelScope.launch {
    val list = async { ContactRepository.getContacts() }
    val total = async { ContactRepository.count() }
    _contactList.value = list.await()
    _total.value = total.await()
}
```

### C8. `Dispatchers.Default` para CPU (menos provável)
Por exemplo, ordenar uma lista grande:
```kotlin
val sorted = withContext(Dispatchers.Default) { list.sortedBy { it.name } }
```
Para poucos itens, ordenar na main já basta.

### C9. `Flow` do Room (bônus ou avançado)
```kotlin
@Query("SELECT * FROM contact") fun getContacts(): Flow<List<Contact>>
val contactList = ContactRepository.getContacts()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
```
A lista se atualiza sozinha depois de salvar ou remover. Não é preciso atualizar `_contactList` manualmente.

### C10. Perguntas conceituais (prováveis se houver parte teórica)
Responda com exemplos do seu app:
1. Por que acessar o banco na main é proibido? (jank/ANR; o Room lança uma exceção)
2. Qual a diferença entre **suspender** e **bloquear**? (`delay` × `Thread.sleep`)
3. Qual a diferença entre **thread e corrotina**? (custo, quem gerencia, cancelamento)
4. Qual a diferença entre `launch`, `async` e `runBlocking`? Qual não usar na UI?
5. Qual dispatcher usar para cada caso (Main, IO ou Default)? Veja os exemplos do slide "Qual dispatcher usar?".
6. Por que usar `viewModelScope` e não `GlobalScope`?
7. O que acontece com as corrotinas do `viewModelScope` quando a tela gira? E quando o ViewModel é destruído?
8. O que é `CoroutineContext`? O que resulta de `Main + Name("a") + IO`?
9. Qual a diferença entre `coroutineScope` e `supervisorScope`?
10. O que significa o cancelamento ser **cooperativo**? Por que relançar a `CancellationException`?
11. Por que o `AsyncTask` foi descontinuado?
12. O que é condição de corrida? Dê um exemplo (o `nextId`).

### C11. Prever a saída dos exemplos de aula (provável se houver parte teórica)
Os exemplos do projeto `ConcurrentKotlin` são ideais para questões do tipo *"o que este código imprime e por quê?"*. Saída esperada e explicação de cada um estão em `RESUMO_CORROTINAS.md`, na seção "Exemplos de aula". O que mais pode ser cobrado:

| Exemplo | Pergunta típica | Resposta curta |
|---|---|---|
| `Launch.kt` | Por que "Hello World" não aparece? | Foi cancelado durante o `delay`. Sem o `cancel()`, o `main` termina antes dos 3 s |
| `Launch.kt` | Por que descomentar `join()` não compila? | `join()` é `suspend`, e o `main()` não é |
| `Async.kt` | Quanto tempo leva? | ~5 s (paralelo, o tempo da mais lenta), não 5,5 s |
| `Async.kt` | Qual frase sai primeiro? | `Hello World`: segue a ordem dos `await()`, não a ordem em que as tarefas terminam |
| `Dispatchers.kt` | Por que a thread se chama `DefaultDispatcher-worker` mesmo no IO? | `IO` e `Default` compartilham o mesmo pool, com limites diferentes |
| `Dispatchers.kt` | Em que dispatcher fica o "After"? | `IO` de novo: o `withContext` volta sozinho |
| `CoroutineContext.kt` | O que `+= Dispatchers.IO` muda? | Só o dispatcher. O nome fica (mapa por tipo, a direita substitui) |
| `CoroutineContext.kt` | O `Job()` do contexto é o `Job` da corrotina? | Não. O `launch` cria um `Job` filho dele |
| `ContextHeritage.kt` | O que o filho herda? | Tudo (dispatcher, nome), menos o `Job`, que é novo e filho do pai |
| `CoroutineScopeVsSupervisorScope.kt` | O que acontece com A e C quando B falha? | Em `coroutineScope`, são cancelados e o erro sobe. Em `supervisorScope`, terminam normalmente |
| `CoroutineScopeVsSupervisorScope.kt` | Por que `throw e` no `catch` da `CancellationException`? | Para não engolir o cancelamento; senão a corrotina continuaria como se nada tivesse acontecido |

### Erros de corrotina que tiram ponto (já aconteceram no app de livros)
- ❌ `launch(Dispatchers.IO)` para **atualizar estado** (`updateCurrent...`, `toggle...`): a tela pode ler o valor antigo.
- ❌ `viewModelScope.launch { }` com DAO bloqueante: crash.
- ❌ `GlobalScope.launch`, `runBlocking` ou `Thread.sleep` no app.
- ❌ Calcular `nextId` em `Dispatchers.IO` com várias corrotinas (condição de corrida).

---

## Tópico 7: funcionalidade extra no tema da prova (~10%)
A P1 (livros) teve o filtro "Show only read books". A P2 pode trazer algo parecido no novo tema, como um filtro, uma ordenação ou uma validação.
- **Filtro:** guarde **só** a flag no ViewModel (`_showOnlyX`) e filtre ao exibir: `if (flag) list.filter { ... } else list`. Não crie uma segunda lista, que fica desatualizada (bug que já tivemos).
- **Item com check no menu:** `trailingIcon = { if (flag) Icon(Icons.Default.Check, ...) }`.
- **Validação de campo** (como o ano): `isError` + `supportingText`, e aceite só dígitos.
- **Campo booleano:** `Switch(checked, onCheckedChange, enabled = isFieldEnabled)`.

---

## Ordem sugerida na prova
1. Gradle (Room/KSP) → Sync → rodar uma vez.
2. Entidade → DAO → Database → Repository.
3. ViewModel (`AndroidViewModel`, `init`, `launch`) e `by viewModels()` → rodar e testar salvar, fechar e reabrir o app.
4. Operações VIEW/EDIT/NEW e remover.
5. Funcionalidade extra e o que mais o enunciado pedir sobre corrotinas.
6. **Teste final:**
   - criar dois itens;
   - visualizar → voltar → "New" (deve abrir vazio);
   - editar;
   - remover;
   - fechar e reabrir o app (os dados continuam);
   - ver se não há crash no Logcat.

Se o app quebrar, procure no Logcat a linha **`Caused by:`**. Ela mostra a causa real.
