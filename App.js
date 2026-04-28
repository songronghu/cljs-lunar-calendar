import './app/index.js'; // 执行 CLJS 编译产物，触发 init
import React from 'react';

export default function App() {
  // 从全局对象中获取 CLJS 注册的组件
  const Root = globalThis.LunarCalendarApp;

  if (!Root) {
     return null; // 或者返回一个 Loading 界面
  }

   return <Root />;
}
