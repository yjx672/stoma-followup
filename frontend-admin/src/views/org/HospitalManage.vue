<template>
  <GenericCrud v-bind="config" />
</template>

<script setup>
import GenericCrud from '../../components/GenericCrud.vue'

const config = {
  "title": "医院管理",
  "description": "维护医院基础信息。",
  "api": "/org/hospitals",
  "searchable": false,
  "columns": [
    {
      "prop": "id",
      "label": "ID",
      "width": 70
    },
    {
      "prop": "hospitalCode",
      "label": "医院编码",
      "width": 130
    },
    {
      "prop": "hospitalName",
      "label": "医院名称",
      "minWidth": 220
    },
    {
      "prop": "levelName",
      "label": "等级",
      "width": 120
    },
    {
      "prop": "status",
      "label": "状态",
      "width": 80,
      "type": "bool"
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
      "prop": "hospitalCode",
      "label": "医院编码",
      "required": true,
      "disabledOnEdit": true
    },
    {
      "prop": "hospitalName",
      "label": "医院名称",
      "required": true
    },
    {
      "prop": "levelName",
      "label": "医院等级",
      "default": "三级甲等"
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
