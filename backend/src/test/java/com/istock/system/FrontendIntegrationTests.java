package com.istock.system;

import com.istock.system.entities.User;
import com.istock.system.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.math.BigInteger;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
class FrontendIntegrationTests {
    @Autowired com.istock.system.repository.ManufacturerRepository manufacturers;
    @Autowired com.istock.system.repository.SupplierRepository suppliers;
    @Autowired com.istock.system.repository.PastilleSkuSequenceRepository skuSequences;
    @Autowired tools.jackson.databind.ObjectMapper json;
    @Autowired com.istock.system.schema.MovementReasonSchemaUpdate movementSchema;
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    record Result(int statusCode, String body) {}

    Result request(String method, String path, String token, String body) throws Exception {
        var builder = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request(HttpMethod.valueOf(method), path)
                .contentType("application/json");
        if (body != null) builder.content(body);
        if (token != null) builder.header("Authorization", "Bearer " + token);
        var response = mvc.perform(builder).andReturn().getResponse();
        return new Result(response.getStatus(), response.getContentAsString());
    }

    String login(String email, String password) throws Exception {
        var response = request("POST", "/api/public/auth/login", null,
                "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
        assertEquals(200, response.statusCode(), response.body());
        var match = Pattern.compile("\"accessToken\":\"([^\"]+)\"").matcher(response.body());
        assertTrue(match.find(), response.body());
        return match.group(1);
    }

    @Test
    void categoryRouteContracts() throws Exception {
        String token = createRouteTestSession("category-routes@example.com", "OPERATOR");
        String base = "/pastilles/categories";
        assertEquals(401, request("GET", base, null, null).statusCode());
        for (String name : List.of(" ", "x".repeat(61))) {
            Result invalid = request("POST", base, token, "{\"name\":\"" + name + "\"}");
            assertEquals(400, invalid.statusCode());
            assertEquals("VALIDATION_ERROR", json.readTree(invalid.body()).get("error").asText());
            assertEquals("name", json.readTree(invalid.body()).get("fields").get(0).get("field").asText());
        }
        Result created = request("POST", base, token, "{\"name\":\"Cátegorias Route\"}");
        assertEquals(201, created.statusCode(), created.body());
        var category = json.readTree(created.body());
        assertEquals(Set.of("id", "name"), category.propertyNames());
        long id = category.get("id").asLong();
        Result duplicate = request("POST", base, token, "{\"name\":\"categorias route\"}");
        assertEquals(409, duplicate.statusCode());
        assertEquals("PASTILLE_CATEGORY_ALREADY_EXISTS", json.readTree(duplicate.body()).get("error").asText());
        assertEquals(409, request("POST", base, token, "{\"name\":\"Sem categoria\"}").statusCode());
        Result renamed = request("PUT", base + "/" + id, token, "{\"name\":\"Route renamed\"}");
        assertEquals(200, renamed.statusCode());
        var rows = json.readTree(request("GET", base, token, null).body());
        var row = rows.valueStream().filter(item -> item.get("id").asLong() == id).findFirst().orElseThrow();
        assertEquals(0, row.get("pastilleCount").asLong());
        assertEquals(200, request("DELETE", base + "/" + id, token, null).statusCode());
        Result missing = request("DELETE", base + "/" + id, token, null);
        assertEquals(404, missing.statusCode());
        assertEquals("PASTILLE_CATEGORY_NOT_FOUND", json.readTree(missing.body()).get("error").asText());
    }

    @Test
    void catalogCrudSharesRecordsWithLegacyRoutes() throws Exception {
        String token = createRouteTestSession("catalog-routes@example.com", "OPERATOR");
        assertRouteCrud("/manufacturers", "/manufacturer", "Manufacturer", token,
                """
                {"name":"Route manufacturer","contact":"Initial contact"}
                """, """
                {"name":"Updated manufacturer","contact":"New contact"}
                """);
        assertRouteCrud("/suppliers", "/supplier", "Supplier", token,
                """
                {"name":"Route supplier","contact":"Initial contact","pastilles":[]}
                """, """
                {"name":"Updated supplier","contact":"New contact","pastilles":[]}
                """);

        var invalid = request("POST", "/suppliers", token, """
                {"name":"Invalid supplier","contact":"Contact","pastilles":[{"id":9223372036854775807}]}
                """);
        assertEquals(400, invalid.statusCode(), invalid.body());
        assertEquals("One or more pastilles were not found", json.readTree(invalid.body()).get("message").asText());
    }

    @Test
    void requestValidationAndLegacyLookups() throws Exception {
        String operator = createRouteTestSession("validation-operator@example.com", "OPERATOR");
        String admin = createRouteTestSession("validation-admin@example.com", "ADMIN");
        for (String path : List.of("/manufacturers", "/suppliers")) {
            for (String body : List.of("{}", "{\"name\":\"Valid\",\"contact\":\" \"}",
                    "{\"name\":\"" + "x".repeat(121) + "\",\"contact\":\"Contact\"}",
                    "{\"id\":0,\"name\":\"Valid\",\"contact\":\"Contact\"}",
                    "{\"name\":\"Valid\",\"contact\":\"Contact\",\"pastilles\":[{\"id\":0}]}")) {
                Result invalid = request("POST", path, operator, body);
                assertEquals(400, invalid.statusCode(), invalid.body());
                assertEquals("VALIDATION_ERROR", json.readTree(invalid.body()).get("error").asText());
            }
            Result created = request("POST", path, operator,
                    "{\"name\":\"Validation partner\",\"contact\":\"Contact\"}");
            assertEquals(201, created.statusCode(), created.body());
            long id = json.readTree(created.body()).get("id").asLong();
            assertEquals(400, request("PUT", path + "/" + id, operator,
                    "{\"name\":\"Valid\",\"contact\":\"\"}").statusCode());
            String legacy = path.equals("/manufacturers") ? "/manufacturer/fetchManufacturer" : "/supplier/fetchSupplier";
            assertEquals(200, request("POST", legacy, operator,
                    "{\"name\":\"Validation partner\"}").statusCode());
        }
        Result login = request("POST", "/api/public/auth/login", null, "{\"email\":\" \",\"password\":\"\"}");
        assertEquals(400, login.statusCode(), login.body());
        assertEquals("VALIDATION_ERROR", json.readTree(login.body()).get("error").asText());
        Result user = request("POST", "/users", admin, "{\"name\":\" \",\"email\":\"a@example.com\",\"active\":true,\"role\":\"Admin\",\"password\":\"password123\"}");
        assertEquals(400, user.statusCode(), user.body());
        assertEquals("VALIDATION_ERROR", json.readTree(user.body()).get("error").asText());
    }

    @Test
    void userCrudAndLegacyRoutesRequireAdmin() throws Exception {
        String adminToken = createRouteTestSession("admin-routes@example.com", "ADMIN");
        String operatorToken = createRouteTestSession("operator-routes@example.com", "OPERATOR");
        String body = """
                {"name":"Route user","email":"created-by-routes@example.com","role":"Operator","active":true,"password":"password123"}
                """;

        for (String base : List.of("/users", "/user")) {
            boolean legacy = base.equals("/user");
            assertEquals(403, request("GET", base, operatorToken, null).statusCode());
            assertEquals(403, request("GET", base + "/1", operatorToken, null).statusCode());
            assertEquals(403, request("POST", base + (legacy ? "/createUser" : ""), operatorToken, body).statusCode());
            assertEquals(403, request("PUT", base + (legacy ? "/updateUser/1" : "/1"), operatorToken, body).statusCode());
            assertEquals(403, request("DELETE", base + (legacy ? "/deleteUser/1" : "/1"), operatorToken, null).statusCode());
        }
        assertEquals(403, request("POST", "/user/fetchUser", operatorToken, body).statusCode());

        assertRouteCrud("/users", "/user", "User", adminToken, body, """
                {"name":"Updated user","email":"created-by-routes@example.com","active":true,"role":"Operator"}
                """);
        var duplicate = request("POST", "/users", adminToken, body.replace(
                "created-by-routes@example.com", "operator-routes@example.com"));
        assertEquals(409, duplicate.statusCode(), duplicate.body());
        assertTrue(json.readTree(duplicate.body()).has("message"));
    }

    @Test
    void userAdministrationPreservesAccountRules() throws Exception {
        String token = createRouteTestSession("rules-admin@example.com", "ADMIN");
        User admin = users.findByEmail("rules-admin@example.com").orElseThrow();
        String body = """
                {"name":" Rule User ","email":" Rules-User@Example.com ","active":true,"role":"Operator","password":"password123"}
                """;
        Result created = request("POST", "/users", token, body);
        assertEquals(201, created.statusCode(), created.body());
        var view = json.readTree(created.body());
        assertEquals(Set.of("id", "name", "email", "active", "role"), view.propertyNames());
        assertEquals("rules-user@example.com", view.get("email").asText());
        long id = view.get("id").asLong();
        User saved = users.findById(id).orElseThrow();
        assertTrue(encoder.matches("password123", saved.getPassword()));
        assertNotEquals("password123", saved.getPassword());
        assertEquals(409, request("POST", "/users", token, body).statusCode());

        String update = """
                {"name":"Rule User","email":"rules-user@example.com","active":true,"role":"Operator"}
                """;
        assertEquals(200, request("PUT", "/users/" + id, token, update).statusCode());
        assertTrue(encoder.matches("password123", users.findById(id).orElseThrow().getPassword()));
        String emptyPassword = update.replace("}", ",\"password\":\"\"}");
        assertEquals(200, request("PUT", "/users/" + id, token, emptyPassword).statusCode());
        assertTrue(encoder.matches("password123", users.findById(id).orElseThrow().getPassword()));
        assertEquals(400, request("POST", "/users", token,
                body.replace("Rules-User@Example.com", "short@example.com").replace("password123", "short")).statusCode());
        assertEquals(400, request("POST", "/users", token,
                body.replace("Rules-User@Example.com", "long@example.com").replace("password123", "é".repeat(37))).statusCode());
        assertEquals(400, request("POST", "/users", token, body.replace("Operator", "Invalid")).statusCode());

        String self = """
                {"name":"Admin","email":"rules-admin@example.com","active":false,"role":"Admin"}
                """;
        assertEquals(409, request("PUT", "/users/" + admin.getId(), token, self).statusCode());
        String demotion = self.replace("false", "true").replace("\"role\":\"Admin\"", "\"role\":\"Operator\"");
        assertEquals(409, request("PUT", "/users/" + admin.getId(), token, demotion).statusCode());
        assertEquals(409, request("DELETE", "/users/" + admin.getId(), token, null).statusCode());
        assertEquals(200, request("DELETE", "/users/" + id, token, null).statusCode());
    }

    @Test
    void openApiShowsCanonicalCrudAndKeepsOtherDomains() throws Exception {
        var response = request("GET", "/v3/api-docs", null, null);
        assertEquals(200, response.statusCode(), response.body());
        var paths = json.readTree(response.body()).get("paths");
        for (String base : List.of("/manufacturers", "/suppliers", "/users")) {
            String item = base + "/{id}";
            assertEquals(Set.of(base, item), paths.propertyNames().stream()
                    .filter(path -> path.equals(base) || path.startsWith(base + "/"))
                    .collect(Collectors.toSet()));
            assertEquals(Set.of("get", "post"), paths.get(base).propertyNames());
            assertEquals(Set.of("get", "put", "delete"), paths.get(item).propertyNames());
        }
        for (String base : List.of("/manufacturer", "/supplier", "/user")) {
            assertFalse(paths.propertyNames().stream().anyMatch(path -> path.equals(base) || path.startsWith(base + "/")));
        }
        assertFalse(paths.has("/api/admin/users"));
        assertFalse(paths.has("/api/inventory"));
        var categories = paths.get("/pastilles/categories");
        var categoryItem = paths.get("/pastilles/categories/{id}");
        for (String operation : List.of("get", "post")) {
            assertEquals("Pastille Categories", categories.get(operation).get("tags").get(0).asText());
            assertTrue(categories.get(operation).get("responses").has("401"));
        }
        for (String operation : List.of("put", "delete")) {
            var spec = categoryItem.get(operation);
            assertEquals("Pastille Categories", spec.get("tags").get(0).asText());
            for (String status : List.of("200", "400", "401", "404", "409")) {
                assertTrue(spec.get("responses").has(status), operation + " " + status);
            }
        }
        assertTrue(categories.get("post").get("responses").has("201"));
        assertTrue(categories.get("post").get("responses").has("409"));
        assertTrue(json.readTree(response.body()).get("components").get("schemas")
                .get("PastilleCategoryListDTO").get("properties").has("pastilleCount"));
        for (String path : List.of("/pastilles", "/api/auth/me", "/pastilles/categories")) {
            assertTrue(paths.has(path), path);
        }
        var requestBodySchema = paths.get("/pastilles").get("post")
                .get("requestBody").get("content").get("application/json").get("schema");
        var pastilleRequestSchema = requestBodySchema.has("$ref")
                ? json.readTree(response.body()).get("components").get("schemas")
                    .get(requestBodySchema.get("$ref").asText().substring(requestBodySchema.get("$ref").asText().lastIndexOf('/') + 1))
                : requestBodySchema;
        assertTrue(pastilleRequestSchema.path("properties").has("sku_code"));
        assertFalse(pastilleRequestSchema.path("required").valueStream()
                .anyMatch(field -> field.asText().equals("sku_code")));
    }

    @Test
    void pastilleSkuIsGeneratedWhenMissingOrBlank() throws Exception {
        String token = createRouteTestSession("pastille-sku-generation@example.com", "OPERATOR");
        var manufacturer = manufacturers.saveAndFlush(new com.istock.system.entities.Manufacturer(
                null, null, "SKU generator manufacturer", "Contact", true));
        BigInteger highestExisting = jdbc.queryForList("SELECT sku_code FROM pastilles", String.class).stream()
                .map(code -> Pattern.compile("^SKU-(\\d+)$").matcher(code))
                .filter(java.util.regex.Matcher::matches)
                .map(matcher -> new BigInteger(matcher.group(1)))
                .max(BigInteger::compareTo)
                .orElse(BigInteger.ZERO);
        highestExisting = highestExisting.max(skuSequences.findById(1L)
                .map(com.istock.system.entities.PastilleSkuSequence::getLastSequence)
                .orElse(BigInteger.ZERO));
        assertEquals(BigInteger.ZERO, highestExisting);
        String commonFields = "\"description\":\"Generated SKU test\",\"minimum_stock_level\":1,\"manufacturer_id\":"
                + manufacturer.getId();

        Result firstGenerated = request("POST", "/pastilles", token, "{" + commonFields + "}");
        assertEquals(201, firstGenerated.statusCode(), firstGenerated.body());
        assertEquals("SKU-001", json.readTree(firstGenerated.body()).get("sku_code").asText());

        BigInteger manualSequence = highestExisting.add(BigInteger.ONE).max(BigInteger.valueOf(998)).add(BigInteger.ONE);
        String manualSku = formatSku(manualSequence);
        Result manual = request("POST", "/pastilles", token,
                "{\"sku_code\":\"" + manualSku + "\"," + commonFields + "}");
        assertEquals(201, manual.statusCode(), manual.body());
        assertEquals(manualSku, json.readTree(manual.body()).get("sku_code").asText());

        List<String> skuFields = List.of(
                "\"sku_code\":null,",
                "\"sku_code\":\"\",",
                "\"sku_code\":\"   \","
        );
        long lastGeneratedId = -1L;
        for (int index = 0; index < skuFields.size(); index++) {
            Result generated = request("POST", "/pastilles", token,
                    "{" + skuFields.get(index) + commonFields + "}");
            assertEquals(201, generated.statusCode(), generated.body());
            assertEquals(formatSku(manualSequence.add(BigInteger.valueOf(index + 1L))),
                    json.readTree(generated.body()).get("sku_code").asText());
            lastGeneratedId = json.readTree(generated.body()).get("id").asLong();
        }

        assertEquals(204, request("DELETE", "/pastilles/" + lastGeneratedId, token, null).statusCode());
        Result afterDelete = request("POST", "/pastilles", token,
                "{" + commonFields + "}");
        assertEquals(201, afterDelete.statusCode(), afterDelete.body());
        assertEquals(formatSku(manualSequence.add(BigInteger.valueOf(4))),
                json.readTree(afterDelete.body()).get("sku_code").asText());

        Result duplicateManual = request("POST", "/pastilles", token,
                "{\"sku_code\":\"" + manualSku + "\"," + commonFields + "}");
        assertEquals(409, duplicateManual.statusCode(), duplicateManual.body());
        assertEquals("PASTILLE_ALREADY_EXISTS", json.readTree(duplicateManual.body()).get("error").asText());
    }

    private String formatSku(BigInteger sequence) {
        String digits = sequence.toString();
        return "SKU-" + "0".repeat(Math.max(0, 3 - digits.length())) + digits;
    }

    private String createRouteTestSession(String email, String role) throws Exception {
        User user = new User();
        user.setName("Route test account");
        user.setEmail(email);
        user.setRole(role);
        user.setPassword(encoder.encode("password123"));
        users.saveAndFlush(user);
        return login(email, "password123");
    }

    private void assertRouteCrud(String base, String legacy, String resource, String token,
                                 String createBody, String updateBody) throws Exception {
        assertEquals(401, request("GET", base, null, null).statusCode());
        assertEquals(401, request("GET", legacy, null, null).statusCode());
        assertEquals(400, request("POST", base, token, "{").statusCode());
        var created = request("POST", base, token, createBody);
        assertEquals(201, created.statusCode(), created.body());
        assertFalse(json.readTree(created.body()).has("password"));
        long id = json.readTree(created.body()).get("id").asLong();
        String item = base + "/" + id;
        String legacyItem = legacy + "/" + id;

        var list = request("GET", base, token, null);
        assertEquals(200, list.statusCode(), list.body());
        assertTrue(json.readTree(list.body()).valueStream().anyMatch(row -> row.get("id").asLong() == id));
        assertEquals(list, request("GET", legacy, token, null));
        var fetched = request("GET", item, token, null);
        assertEquals(200, fetched.statusCode(), fetched.body());
        assertEquals(fetched, request("GET", legacyItem, token, null));
        assertEquals(fetched, request("POST", legacy + "/fetch" + resource, token, createBody));

        var updated = request("PUT", item, token, updateBody);
        assertEquals(200, updated.statusCode(), updated.body());
        assertEquals(json.readTree(updateBody).get("name"), json.readTree(updated.body()).get("name"));
        assertEquals(updated, request("GET", legacyItem, token, null));
        assertEquals(200, request("DELETE", legacy + "/delete" + resource + "/" + id, token, null).statusCode());
        assertEquals(404, request("GET", item, token, null).statusCode());

        var legacyCreated = request("POST", legacy + "/create" + resource, token, createBody);
        assertEquals(201, legacyCreated.statusCode(), legacyCreated.body());
        long legacyId = json.readTree(legacyCreated.body()).get("id").asLong();
        var legacyUpdated = request("PUT", legacy + "/update" + resource + "/" + legacyId, token, updateBody);
        assertEquals(200, legacyUpdated.statusCode(), legacyUpdated.body());
        assertEquals(legacyUpdated, request("GET", base + "/" + legacyId, token, null));
        assertEquals(200, request("DELETE", base + "/" + legacyId, token, null).statusCode());
        assertEquals(404, request("GET", legacy + "/" + legacyId, token, null).statusCode());
    }

    @Test
    void jwtLoginPermissionsInventoryAndAccountChanges() throws Exception {
        User admin = new User();
        admin.setName("Admin"); admin.setEmail("integration@example.com");
        admin.setRole("ADMIN"); admin.setPassword(encoder.encode("password123"));
        users.saveAndFlush(admin);
        assertEquals(401, request("GET", "/api/inventory", null, null).statusCode());
        assertEquals(401, request("POST", "/api/public/auth/login", null,
                "{\"email\":\"integration@example.com\",\"password\":\"wrong\"}").statusCode());
        String token = login(admin.getEmail(), "password123");
        var me = request("GET", "/api/auth/me", token, null);
        assertEquals(200, me.statusCode(), me.body());
        assertTrue(me.body().contains("\"role\":\"Admin\""));
        assertFalse(me.body().contains("password"));
        assertEquals(200, request("GET", "/users", token, null).statusCode());
        assertEquals(404, request("GET", "/api/inventory", token, null).statusCode());
        assertEquals(404, request("GET", "/api/admin/users", token, null).statusCode());
        var created = request("POST", "/users", token,
                "{\"name\":\"Operator\",\"email\":\"operator@example.com\",\"password\":\"password123\",\"role\":\"Operator\",\"active\":true}");
        assertEquals(201, created.statusCode(), created.body());
        String operatorToken = login("operator@example.com", "password123");
        assertEquals(403, request("GET", "/users", operatorToken, null).statusCode());
        assertEquals(409, request("DELETE", "/users/" + admin.getId(), token, null).statusCode());
        assertEquals(409, request("PUT", "/users/" + admin.getId(), token,
                "{\"name\":\"Admin\",\"email\":\"integration@example.com\",\"role\":\"Operator\",\"active\":true}").statusCode());
        User operator = users.findByEmail("operator@example.com").orElseThrow();
        var update = request("PUT", "/user/updateUser/" + operator.getId(), token,
                "{\"name\":\"Operator\",\"email\":\"operator@example.com\",\"password\":\"newpassword123\",\"role\":\"Operator\",\"active\":true}");
        assertEquals(200, update.statusCode(), update.body());
        login("operator@example.com", "newpassword123");
        operator = users.findById(operator.getId()).orElseThrow();
        operator.setActive(false); users.saveAndFlush(operator);
        assertEquals(401, request("GET", "/api/auth/me", operatorToken, null).statusCode());
        users.delete(operator);
        assertEquals(401, request("GET", "/api/auth/me", operatorToken, null).statusCode());
        assertEquals(401, request("GET", "/api/inventory", "invalid", null).statusCode());
    }

    @Test
    void customReasonLifecycleAndPastilleDeletion() throws Exception {
        User operator = new User();
        operator.setName("Stock operator");
        operator.setEmail("stock-lifecycle@example.com");
        operator.setRole("OPERATOR");
        operator.setPassword(encoder.encode("password123"));
        users.saveAndFlush(operator);
        String token = login(operator.getEmail(), "password123");
        String reasons = "/reason-movement";
        assertEquals(401, request("GET", reasons, null, null).statusCode());
        assertEquals(401, request("DELETE", "/pastilles/1", null, null).statusCode());
        assertEquals(400, request("POST", reasons, token, "{}").statusCode());
        var created = request("POST", reasons, token, """
                {"description":"Custom purchase","type":"IN"}
                """);
        assertEquals(201, created.statusCode(), created.body());
        long reasonId = json.readTree(created.body()).get("id").asLong();
        String reason = reasons + "/" + reasonId;
        var invalid = request("PUT", reason, token, """
                {"description":"Custom purchase"}
                """);
        assertEquals(400, invalid.statusCode());
        assertTrue(invalid.body().contains("is_active"));
        var maker = manufacturers.save(new com.istock.system.entities.Manufacturer(null, null, "Lifecycle maker", "Contact", true));
        var vendor = suppliers.save(new com.istock.system.entities.Supplier(null, "Lifecycle vendor", "Contact", true));
        String catalog = "/pastilles/categories";
        var category = request("POST", catalog, token, """
                {"name":"Lifecycle category"}
                """);
        assertEquals(201, category.statusCode());
        long categoryId = json.readTree(category.body()).get("id").asLong();
        String deleteCategory = catalog + "/" + categoryId;
        assertEquals(401, request("DELETE", deleteCategory, null, null).statusCode());
        var product = request("POST", "/pastilles", token, """
                {"sku_code":"LIFECYCLE-TEST","description":"Insert","minimum_stock_level":1,"manufacturer_id":%d,"supplier_ids":[%d],"category":{"id":%d}}
                """.formatted(maker.getId(), vendor.getId(), categoryId));
        assertEquals(201, product.statusCode(), product.body());
        long id = json.readTree(product.body()).get("id").asLong();
        Result linkedCategory = request("DELETE", deleteCategory, token, null);
        assertEquals(409, linkedCategory.statusCode());
        assertEquals("PASTILLE_CATEGORY_IN_USE", json.readTree(linkedCategory.body()).get("error").asText());
        var rows = json.readTree(request("GET", catalog, token, null).body());
        var listed = rows.valueStream().filter(c -> c.get("id").asLong() == categoryId).findFirst().orElseThrow();
        assertEquals(1, listed.get("pastilleCount").asLong());
        String deleteMaker = "/manufacturer/deleteManufacturer/" + maker.getId();
        String deleteVendor = "/supplier/deleteSupplier/" + vendor.getId();
        for (String path : List.of("/manufacturers/" + maker.getId(), "/suppliers/" + vendor.getId())) {
            var linked = request("DELETE", path, token, null);
            assertEquals(409, linked.statusCode(), linked.body());
            assertTrue(json.readTree(linked.body()).get("message").asText().contains("Remove the pastille links"));
        }
        assertEquals(409, request("DELETE", deleteMaker, token, null).statusCode());
        assertEquals(409, request("DELETE", deleteVendor, token, null).statusCode());
        String customEntry = """
                {"pastille":%d,"custom_reason":"  Retorno da bancada  ","quantity":2}
                """.formatted(id);
        jdbc.execute("ALTER TABLE movement ALTER COLUMN reason_movement_id SET NOT NULL");
        var conflict = request("POST", "/movement", token, customEntry);
        assertEquals(409, conflict.statusCode());
        assertEquals("MOVEMENT_CONFLICT", json.readTree(conflict.body()).get("error").asText());
        assertEquals(0, jdbc.queryForObject("SELECT current_balance FROM pastilles WHERE id = ?", Integer.class, id));
        movementSchema.run();
        movementSchema.run();
        var singleUse = request("POST", "/movement", token, customEntry);
        assertEquals(201, singleUse.statusCode(), singleUse.body());
        var savedReason = json.readTree(singleUse.body()).get("reason");
        assertEquals("Retorno da bancada", savedReason.get("description").asText());
        assertEquals("IN", savedReason.get("type").asText());
        assertTrue(savedReason.get("id").isNull());
        assertTrue(request("GET", "/movement?type=IN&pastille_id=" + id, token, null).body().contains("Retorno da bancada"));
        assertEquals("[]", request("GET", "/movement?type=OUT&pastille_id=" + id, token, null).body());
        assertFalse(request("GET", reasons, token, null).body().contains("Retorno da bancada"));
        for (String invalidFields : new String[] { "", ",\"custom_reason\":\"   \"", ",\"custom_reason\":\"x\",\"reason_movement_id\":" + reasonId }) {
            assertEquals(400, request("POST", "/movement", token,
                    "{\"pastille\":" + id + ",\"quantity\":2" + invalidFields + "}").statusCode());
        }
        String movement = """
                {"pastille":%d,"reason_movement_id":%d,"quantity":2}
                """.formatted(id, reasonId);
        assertEquals(201, request("POST", "/movement", token, movement).statusCode());
        assertEquals(204, request("DELETE", reason, token, null).statusCode());
        assertEquals(404, request("POST", "/movement", token, movement).statusCode());
        assertTrue(request("GET", reasons + "?is_active=false", token, null).body().contains("Custom purchase"));
        assertFalse(request("GET", reasons + "?is_active=true", token, null).body().contains("Custom purchase"));
        String history = "/movement?pastille_id=" + id;
        assertTrue(request("GET", history, token, null).body().contains("Custom purchase"));
        assertEquals(200, request("PUT", reason, token, """
                {"description":"Renamed purchase","is_active":true}
                """).statusCode());
        assertTrue(request("GET", "/movement/reasons", token, null).body().contains("Renamed purchase"));
        assertEquals(201, request("POST", "/movement", token, movement).statusCode());
        assertEquals(204, request("DELETE", "/pastilles/" + id, token, null).statusCode());
        assertEquals(404, request("GET", "/pastilles/" + id, token, null).statusCode());
        assertEquals("[]", request("GET", history, token, null).body());
        assertEquals(200, request("GET", reason, token, null).statusCode());
        assertTrue(suppliers.existsById(vendor.getId()));
        assertTrue(manufacturers.existsById(maker.getId()));
        var deletedCategory = request("DELETE", deleteCategory, token, null);
        assertEquals(200, deletedCategory.statusCode());
        assertEquals(categoryId, json.readTree(deletedCategory.body()).get("id").asLong());
        assertEquals(404, request("DELETE", deleteCategory, token, null).statusCode());
        assertEquals(200, request("DELETE", deleteMaker, token, null).statusCode());
        assertEquals(200, request("DELETE", deleteVendor, token, null).statusCode());
        assertFalse(manufacturers.existsById(maker.getId()));
        assertFalse(suppliers.existsById(vendor.getId()));
        assertEquals(404, request("DELETE", "/pastilles/" + id, token, null).statusCode());
        assertEquals(404, request("DELETE", reasons + "/" + Long.MAX_VALUE, token, null).statusCode());
    }
}
