<template>
  <GenericCrud v-bind="config" />
</template>

<script setup>
import GenericCrud from '../../components/GenericCrud.vue'

const config = {
  "title": "数据字典",
  "description": "维护系统字典类型与字典项，供业务下拉与状态展示使用。",
  "api": "/adm/dicts",
  "searchable": false,
  "columns": [
    {
      "prop": "id",
      "label": "ID",
      "width": 70
    },
    {
      "prop": "dictCode",
      "label": "字典编码",
      "width": 160
    },
    {
      "prop": "dictName",
      "label": "字典名称",
      "width": 180
    },
    {
      "prop": "status",
      "label": "状态",
      "width": 90
    },
    {
      "prop": "remark",
      "label": "备注",
      "minWidth": 220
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
      "prop": "dictCode",
      "label": "字典编码",
      "required": true
    },
    {
      "prop": "dictName",
      "label": "字典名称",
      "required": true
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
    },
    {
      "prop": "remark",
      "label": "备注",
      "type": "textarea",
      "span": 2
    }
  ]
}
</script>
