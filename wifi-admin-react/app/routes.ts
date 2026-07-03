import { type RouteConfig, index, route } from "@react-router/dev/routes";

export default [
  index("routes/home.tsx"),
  route("parameter-update", "routes/parameter-update.tsx"),
  route("parameter-get", "routes/parameter-get.tsx"),
] satisfies RouteConfig;
