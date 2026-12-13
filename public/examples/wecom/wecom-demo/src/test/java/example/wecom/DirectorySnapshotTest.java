package example.wecom;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.nio.file.*;
import java.time.Clock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class DirectorySnapshotTest {
    @TempDir Path directory;
    private MockRestServiceServer server;
    private DirectorySnapshot snapshot;
    @BeforeEach void setup() {
        var builder = RestClient.builder().baseUrl("https://qyapi.weixin.qq.com");
        server = MockRestServiceServer.bindTo(builder).build();
        snapshot = new DirectorySnapshot(new WeComClient(builder.build(),
                new WeComProperties("demo-corp", "demo-secret", 1000002), Clock.systemUTC()), "demo-corp", Clock.systemUTC());
    }

    @Test void traversesOnlyScopeAndMergesMembersAcrossDepartments() throws Exception {
        root();
        members(2, "{\"errcode\":0,\"userlist\":[{\"userid\":\"shared\",\"name\":\"同事甲\"}]}");
        members(3, "{\"errcode\":0,\"userlist\":[{\"userid\":\"shared\",\"name\":\"同事甲\"},{\"userid\":\"reader\",\"name\":\"同事乙\"}]}");
        Path output = directory.resolve("directory.json");
        var result = snapshot.save(2, output);
        assertThat(result.departments()).extracting(DirectorySnapshot.Department::id).containsExactly(2L, 3L);
        assertThat(result.members()).hasSize(2);
        assertThat(result.members().get(0).scopedDepartments()).containsExactly(2L, 3L);
        assertThat(Files.readString(output)).contains("demo-corp", "shared").doesNotContain("无关部门");
        server.verify();
    }

    @Test void retainsOldSnapshotWhenAnyRemoteReadFails() throws Exception {
        Path output = directory.resolve("directory.json"); Files.writeString(output, "previous-snapshot");
        root(); members(2, "{\"errcode\":0,\"userlist\":[]}"); members(3, "{\"errcode\":60020}");
        assertThatThrownBy(() -> snapshot.save(2, output)).hasMessageContaining("60020");
        assertThat(Files.readString(output)).isEqualTo("previous-snapshot");
        server.verify();
    }

    @Test void rejectsMissingScopeRootBeforeReadingMembers() {
        token();
        server.expect(queryParam("id", "2")).andRespond(withSuccess("{\"errcode\":0,\"department\":[]}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> snapshot.collect(2)).hasMessageContaining("范围根部门");
        server.verify();
    }

    private void root() {
        token();
        server.expect(queryParam("id", "2")).andRespond(withSuccess("{\"errcode\":0,\"department\":["
                + "{\"id\":2,\"parentid\":1,\"name\":\"测试组\"},{\"id\":3,\"parentid\":2,\"name\":\"报表组\"},"
                + "{\"id\":99,\"parentid\":1,\"name\":\"无关部门\"}]}", MediaType.APPLICATION_JSON));
    }
    private void token() {
        server.expect(queryParam("corpsecret", "demo-secret"))
                .andRespond(withSuccess("{\"access_token\":\"token-demo\",\"expires_in\":7200}", MediaType.APPLICATION_JSON));
    }
    private void members(int id, String response) {
        server.expect(queryParam("department_id", Integer.toString(id))).andRespond(withSuccess(response, MediaType.APPLICATION_JSON));
    }
}
