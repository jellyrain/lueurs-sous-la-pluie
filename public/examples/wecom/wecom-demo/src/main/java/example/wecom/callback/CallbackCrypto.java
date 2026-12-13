package example.wecom.callback;

import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class CallbackCrypto {
    private final String token;
    private final byte[] key;
    private final byte[] corpId;
    private final Clock clock;

    public CallbackCrypto(String token, String encodingAesKey, String corpId, Clock clock) {
        if (token == null || token.isBlank() || encodingAesKey == null || encodingAesKey.length() != 43) {
            throw new IllegalArgumentException("请配置回调 Token 和 43 位 EncodingAESKey");
        }
        this.token = token;
        this.key = Base64.getDecoder().decode(encodingAesKey + "=");
        if (key.length != 32) throw new IllegalArgumentException("EncodingAESKey 必须解码为 32 字节");
        this.corpId = corpId.getBytes(StandardCharsets.UTF_8);
        this.clock = clock;
    }

    public String verifyAndDecrypt(String encrypted, String signature, String timestamp, String nonce) {
        try {
            if (encrypted == null || encrypted.length() > 1_048_576 || signature == null || signature.length() != 40
                    || nonce == null || nonce.isBlank() || nonce.length() > 256) throw new IllegalArgumentException();
            long time = Long.parseLong(timestamp);
            long now = clock.instant().getEpochSecond();
            if (time < now - 300 || time > now + 300) throw new IllegalArgumentException();
            String[] pieces = {token, timestamp, nonce, encrypted};
            Arrays.sort(pieces);
            byte[] digest = MessageDigest.getInstance("SHA-1")
                    .digest(String.join("", pieces).getBytes(StandardCharsets.UTF_8));
            if (!MessageDigest.isEqual(digest, HexFormat.of().parseHex(signature))) throw new IllegalArgumentException();
            byte[] ciphertext = Base64.getDecoder().decode(encrypted);
            if (ciphertext.length == 0 || ciphertext.length % 16 != 0) throw new IllegalArgumentException();
            var cipher = Cipher.getInstance("AES/CBC/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(key, 0, 16));
            byte[] padded = cipher.doFinal(ciphertext);
            int padding = padded[padded.length - 1] & 255;
            if (padding < 1 || padding > 32 || padding > padded.length) throw new IllegalArgumentException();
            for (int index = padded.length - padding; index < padded.length; index++) {
                if ((padded[index] & 255) != padding) throw new IllegalArgumentException();
            }
            int end = padded.length - padding;
            if (end < 20) throw new IllegalArgumentException();
            int length = ByteBuffer.wrap(padded, 16, 4).getInt();
            if (length < 0 || length > end - 20) throw new IllegalArgumentException();
            byte[] receiver = Arrays.copyOfRange(padded, 20 + length, end);
            if (!MessageDigest.isEqual(corpId, receiver)) throw new IllegalArgumentException();
            return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(padded, 20, length)).toString();
        } catch (Exception exception) {
            throw new IllegalArgumentException("回调签名、时间或密文校验失败");
        }
    }
}
