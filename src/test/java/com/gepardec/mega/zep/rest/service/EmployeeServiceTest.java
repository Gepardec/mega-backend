package com.gepardec.mega.zep.rest.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gepardec.mega.helper.ResourceFileService;
import com.gepardec.mega.zep.rest.client.ZepEmployeeRestClient;
import com.gepardec.mega.zep.rest.dto.ZepEmployee;
import com.gepardec.mega.zep.rest.dto.ZepResponse;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@QuarkusTest
class EmployeeServiceTest {

    @RestClient
    @InjectMock
    ZepEmployeeRestClient zepEmployeeRestClient;

    @Inject
    EmployeeService employeeService;

    @Inject
    ResourceFileService resourceFileService;

    @Inject
    ObjectMapper objectMapper;

    @BeforeEach
    void init() {
        List<String> responseJson = resourceFileService.getDirContents("/users");

        IntStream.range(0, responseJson.size()).forEach(
                i -> {
                    try {
                        ZepResponse<List<ZepEmployee>> response = objectMapper.readValue(responseJson.get(i), new TypeReference<>() {
                        });
                        when(zepEmployeeRestClient.getAllEmployeesOfPage(i + 1))
                                .thenReturn(Uni.createFrom().item(response));
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }
        );
    }

    @Test
    void getZepEmployees_whenEmployeesList() {
        List<String> employeeNames = List.of("000-duser", "001-tuser", "007-jbond");

        List<ZepEmployee> employees = employeeService.getZepEmployees();

        employees.forEach(employee -> assertThat(employeeNames).contains(employee.username()));
    }
}
