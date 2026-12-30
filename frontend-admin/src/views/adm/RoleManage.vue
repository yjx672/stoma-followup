<template>
  <GenericCrud v-bind="config" />
</template>

<script setup>
import GenericCrud from '../../components/GenericCrud.vue'

const config = {
  "title": "角色管理",
  "description": "维护系统角色与数据范围（全科 / 本人 / 患者本人）。",
  "api": "/adm/roles",
  "searchable": false,
  "columns": [
    {
      "prop": "id",
      "label": "ID",
      "width": 70
    },
    {
      "prop": "roleCode",
      "label": "角色编码",
      "width": 150
    },
    {
      "prop": "roleName",
      "label": "角色名称",
      "width": 160
    },
    {
      "prop": "dataScope",
      "label": "数据范围",
      "width": 130
    },
    {
      "prop": "status",
      "label": "状态",
      "width": 90
    },
    {
      "prop": "createTime",
      "label": "创建时间",
      "width": 160,
      "type": "datetime"
    }
  ],
  "formFields": [
    {
      "prop": "roleCode",
      "label": "角色编码",
      "required": true,
      "placeholder": "如 MEDICAL / DEPT_ADMIN"
    },
    {
      "prop": "roleName",
      "label": "角色名称",
      "required": true
    },
    {
      "prop": "dataScope",
      "label": "数据范围",
      "type": "select",
      "default": "DEPT",
      "options": [
        {
          "label": "本科室全量",
          "value": "DEPT"
        },
        {
          "label": "仅本人主管",
          "value": "SELF"
        },
        {
          "label": "仅患者本人",
          "value": "PATIENT_SELF"
        }
      ]
    },
    {
      "prop": "status",
      "label": "状态",
      "type": "select",
      "default": "ACTIVE",
      "options": [
        {
          "label": "启用",
          "value": "ACTIVE"
        },
        {
          "label": "停用",
          "value": "DISABLED"
        }
      ]
    }
  ]
}
</script>
