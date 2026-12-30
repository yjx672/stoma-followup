<template>
  <GenericCrud v-bind="config" />
</template>

<script setup>
import GenericCrud from '../../components/GenericCrud.vue'

const config = {
  "title": "医护档案",
  "description": "管理科室医护人员档案与工号信息。",
  "api": "/org/staff",
  "columns": [
    {
      "prop": "id",
      "label": "ID",
      "width": 70
    },
    {
      "prop": "staffNo",
      "label": "工号",
      "width": 100
    },
    {
      "prop": "realName",
      "label": "姓名",
      "width": 110
    },
    {
      "prop": "roleNames",
      "label": "角色",
      "width": 120
    },
    {
      "prop": "deptName",
      "label": "科室",
      "minWidth": 160
    },
    {
      "prop": "staffPosition",
      "label": "岗位",
      "width": 110
    },
    {
      "prop": "title",
      "label": "职称",
      "width": 100
    },
    {
      "prop": "phoneMasked",
      "label": "手机号",
      "width": 120
    },
    {
      "prop": "workStatus",
      "label": "在职",
      "width": 80,
      "type": "bool"
    }
  ],
  "formFields": [
    {
      "prop": "username",
      "label": "登录账号",
      "required": true,
      "disabledOnEdit": true
    },
    {
      "prop": "password",
      "label": "初始密码",
      "placeholder": "不填则默认 123456"
    },
    {
      "prop": "realName",
      "label": "姓名",
      "required": true
    },
    {
      "prop": "staffNo",
      "label": "工号",
      "required": true
    },
    {
      "prop": "roleCode",
      "label": "角色",
      "type": "select",
      "default": "MEDICAL",
      "options": [
        {
          "label": "医护人员",
          "value": "MEDICAL"
        },
        {
          "label": "科室负责人",
          "value": "DEPT_ADMIN"
        }
      ]
    },
    {
      "prop": "deptId",
      "label": "科室ID",
      "type": "number",
      "default": 1
    },
    {
      "prop": "staffPosition",
      "label": "岗位",
      "type": "select",
      "default": "NURSE",
      "options": [
        {
          "label": "护理",
          "value": "NURSE"
        },
        {
          "label": "医生",
          "value": "DOCTOR"
        },
        {
          "label": "科室负责人",
          "value": "DEPT_HEAD"
        }
      ]
    },
    {
      "prop": "title",
      "label": "职称",
      "default": "护师"
    },
    {
      "prop": "phone",
      "label": "手机号",
      "placeholder": "11位手机号"
    },
    {
      "prop": "workStatus",
      "label": "在职",
      "type": "switch",
      "default": 1
    }
  ]
}
</script>
