# Zen TV local cryptographic module

## Status and scope

This port adds local JCA key generation and digest operations, with injected boundaries for
device identity and token issuance. It does **not** reproduce Zina TV authentication,
header construction, encryption/decryption, or signing. The APKTool project was inspected
read-only and was not modified.

The local primitives require the caller to provide the algorithm, key size, and bytes.
No protocol defaults, keys, salts, IVs, token encoding, or identity source are chosen.
Token requests/responses are opaque backend-defined bytes. The backend specification and
an approved device-enrollment policy are prerequisites for implementing the two interfaces.

## Decompiled interface map

These are the relevant app-owned security declarations located in Smali:

| Class / operation | JNI declaration and data types | Loading / initialization | What is and is not established |
|---|---|---|---|
| `com.app.core.data.security.hashing.HashGenerator` | `nativeGenerateSha1Hash(String): String`; wrapper `a(String): String` | Singleton initialization loads `libhash`; no method-specific parameters beyond the input string | The method name indicates SHA-1 but native behavior, input encoding, output encoding, and error behavior are unavailable. This port does not call or emulate it. |
| `com.app.core.data.security.NativeUtil` | `generateHashedHeader(String, long): String`; metadata names the inputs `macAddress` and `utcTimestamp` | Singleton initialization loads `libutil` | Header semantics, canonicalization, secret inputs, output format, and server contract are unknown. Not implemented. |
| `com.app.core.data.security.decryption.AESDecryption` | `nativeDecrypt(byte[], String, String): byte[]`; wrapper accepts a Base64 string and returns a string | Constructed with two strings; class initialization loads `libaes` | The wrapper decodes Base64, passes the byte array and stored strings to JNI, and converts returned bytes to text. The actual cipher/mode/padding/key/IV interpretation is unknown. Not implemented. |

No app-owned `TokenGenerator` or `DeviceIdentity` class/interface was found in the
decompiled tree. No Java/Smali signature for binary-only signing or authentication operations
was established. Accordingly, no token format, signing behavior, or authentication protocol
is inferred.

One bundled, obfuscated Tink `KmsClient` implementation (`o9`) initializes the Android
KeyStore and contains a key-creation path configured for AES, 256 bits, GCM, and NoPadding.
That is evidence about this bundled library path only; it is not evidence that these are the
right settings for Zen TV's protocol or for this module.

The broader decoded project also has media, graphics, and ObjectBox JNI declarations; those
are unrelated to this cryptographic port.

## Native libraries, ABI, and integration assessment

The Zina APK contains `liblibaes.so`, `liblibhash.so`, and `liblibutil.so` under both
`armeabi-v7a` and `arm64-v8a`. That confirms those binary variants were packaged, not that
their ABI level, NDK/toolchain compatibility, provenance, source availability, or behavior
is suitable for Zen TV. The decoded project has no corresponding native source or reproducible
build metadata.

The available files do not establish redistribution or derivative-work rights for those
three native libraries. Their technical compatibility and legal permission therefore remain
unverified; do not copy them into Zen TV absent provenance and explicit licensing/authorization.
This module instead uses Android's Java Cryptography Architecture and adds no native library,
JNI declaration, or ABI filter. Zen TV's existing `armeabi-v7a` and `arm64-v8a` targets remain
applicable without crypto-specific native builds.

## Module behavior and initialization

| Component | Operation | Work location / required input |
|---|---|---|
| `KeyGenerator` | `generateSecretKey(algorithm, keySizeBits): SecretKey` | Local JCA provider, initialized per call with an OS-backed `SecureRandom` and caller-supplied algorithm/size. Provider/unsupported-size failures propagate. |
| `HashGenerator` | `digest(algorithm, input): ByteArray` | Local JCA provider. Algorithm and exact input bytes are caller-supplied; no text encoding is imposed. Provider failures propagate. |
| `TokenGenerator` | `suspend generate(backendDefinedRequest): ByteArray` | Inject an authorized backend adapter. The request and backend-issued result are opaque; this port does not synthesize token bytes. |
| `DeviceIdentity` | `currentIdentity(): ByteArray` | Inject an implementation backed by the approved identity/enrollment policy. No hardware ID, installation ID, or identity representation is selected here. |
| `CryptoProvider` | Holds the four dependencies | Construct at the app's dependency-injection/composition boundary; there is no native library load or static crypto initialization. |

No keys or credentials are logged by this module. Callers must also avoid logging the
returned key, digest when sensitive, device identity, backend request, and issued token.
The key API returns a `SecretKey`; it does not persist the key or promise hardware-backed
storage.

## Integration

The source is under
`app/src/main/java/com/nuvio/tv/core/security/crypto/`. No Gradle dependency or CMake
change is required. At an approved DI/composition boundary, instantiate the local primitives
and supply implementations only after the backend and identity contracts are approved:

```kotlin
val cryptoProvider = CryptoProvider(
    keyGenerator = KeyGenerator(),
    hashGenerator = HashGenerator(),
    tokenGenerator = approvedBackendTokenGenerator,
    deviceIdentity = approvedDeviceIdentity
)
```

`approvedBackendTokenGenerator` must implement `TokenGenerator` using the documented backend
flow; `approvedDeviceIdentity` must implement `DeviceIdentity` without exposing identity
material to logs/analytics. Until those contracts exist, keep these interfaces unbound and
do not use the module to authenticate to another service. For hashing/key generation, supply
only algorithms and sizes explicitly approved for the particular Zen TV use case; there is
deliberately no default.

The existing Android build script contains Zina-named configuration hooks. This port does
not read or use them; confirm any such settings' provenance and avoid embedding reusable
credentials or private material in app `BuildConfig` fields.

The build already has local JUnit 4 support. Run the focused suite from the Zen TV project:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests "com.nuvio.tv.core.security.crypto.CryptoProviderTest"
```

## Test vectors and evidence limits

The SHA-256 vectors for the empty byte sequence and UTF-8 `"abc"` verify the generic local
digest adapter against known-answer values. They are **not** evidence that the Zina JNI
function uses SHA-256 or matches the wrapper's named SHA-1 operation. Key generation tests
check the explicitly requested HmacSHA256/256-bit JCA test configuration; key material is
random and intentionally has no deterministic vector.

No backend-issued fixtures, protocol specification, native source, or authorized test service
was present. Backend token handling, device enrollment, authentication, and cryptographic
parity with the original native library remain unverified and intentionally unimplemented.
