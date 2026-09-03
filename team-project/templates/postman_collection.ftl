<#-- Postman Collection v2.1: one folder per entity, CRUD + search. -->
{
  "info": {
    "name": "AdminGen - ${model.title}",
    "description": "Generated from the ${model.name} model. Start the API (`run.ps1` or `mvn spring-boot:run`) then send requests.",
    "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"
  },
  "variable": [
    { "key": "baseUrl", "value": "http://127.0.0.1:${model.serverPort?c}" },
    { "key": "id", "value": "1" }
  ],
  "item": [
<#list model.entities as entity>
    {
      "name": "${entity.pluralLabel}",
      "item": [
        {
          "name": "List ${entity.pluralLabel}",
          "request": {
            "method": "GET",
            "header": [],
            "url": "{{baseUrl}}/api/${entity.tableName}?page=0&size=20"
          }
        },
        {
          "name": "Get ${entity.label} by id",
          "request": {
            "method": "GET",
            "header": [],
            "url": "{{baseUrl}}/api/${entity.tableName}/{{id}}"
          }
        },
<#list entity.searchableProperties as p>
        {
          "name": "Search ${entity.pluralLabel} by ${p.name}",
          "request": {
            "method": "GET",
            "header": [],
            "url": "{{baseUrl}}/api/${entity.tableName}/search/by-${p.columnName?replace('_', '-')}?value=a"
          }
        },
</#list>
        {
          "name": "Create ${entity.label}",
          "request": {
            "method": "POST",
            "header": [{ "key": "Content-Type", "value": "application/json" }],
            "body": {
              "mode": "raw",
              "raw": "${entity.exampleJson()?json_string}",
              "options": { "raw": { "language": "json" } }
            },
            "url": "{{baseUrl}}/api/${entity.tableName}"
          }
        },
<#if entity.firstRequiredPropertyName??>
        {
          "name": "Create ${entity.label} (missing ${entity.firstRequiredPropertyName})",
          "request": {
            "method": "POST",
            "header": [{ "key": "Content-Type", "value": "application/json" }],
            "body": {
              "mode": "raw",
              "raw": "${entity.exampleJson(entity.firstRequiredPropertyName)?json_string}",
              "options": { "raw": { "language": "json" } }
            },
            "url": "{{baseUrl}}/api/${entity.tableName}"
          }
        },
</#if>
        {
          "name": "Update ${entity.label}",
          "request": {
            "method": "PUT",
            "header": [{ "key": "Content-Type", "value": "application/json" }],
            "body": {
              "mode": "raw",
              "raw": "${entity.exampleJson()?json_string}",
              "options": { "raw": { "language": "json" } }
            },
            "url": "{{baseUrl}}/api/${entity.tableName}/{{id}}"
          }
        },
        {
          "name": "Delete ${entity.label}",
          "request": {
            "method": "DELETE",
            "header": [],
            "url": "{{baseUrl}}/api/${entity.tableName}/{{id}}"
          }
        }
      ]
    }<#if entity_has_next>,</#if>
</#list>
  ]
}
