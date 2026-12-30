<template>
  <GenericCrud v-bind="config" />
</template>

<script setup>
import GenericCrud from '../../components/GenericCrud.vue'

const config = {
  "title": "科室管理",
  "description": "维护医院科室与试点科室标识。",
  "api": "/org/departments",
  "searchable": false,
  "columns": [
    {
      "prop": "id",
      "label": "ID",
      "width": 70
    },
    {
      "prop": "hospitalName",
      "label": "所属医院",
      "minWidth": 180
    },
    {
      "prop": "deptCode",
      "label": "科室编码",
      "width": 120
    },
    {
      "prop": "deptName",
      "label": "科室名称",
      "minWidth": 180
    },
    {
      "prop": "isPilot",
      "label": "试点科室",
      "width": 95,
      "type": "bool"
    },
    {
      "prop": "status",
      "label": "状态",
      "width": 80,
      "type": "bool"
    }
  ],
  "formFields": [
    {
      "prop": "hospitalId",
      "label": "所属医院ID",
      "type": "number",
      "required": true,
      "default": 1
    },
    {
      "prop": "deptCode",
      "label": "科室编码",
      "required": true,
      "default": "GSWK"
    },
    {
      "prop": "deptName",
      "label": "科室名称",
      "required": true
    },
    {
      "prop": "isPilot",
      "label": "试点科室",
      "type": "switch",
      "default": 1
    },
    {
      "prop": "status",
      "label": "启用",
      "type": "switch",
      "default": 1
    }
  ]
}
</script>
