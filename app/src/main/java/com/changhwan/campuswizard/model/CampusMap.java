package com.changhwan.campuswizard.model;

import java.util.ArrayList;
import java.util.Arrays;

// 지도 그림용 캠퍼스 데이터 (res/raw/campus_map.txt, tools/gen_buildings.js 가 만듦)
// 좌표는 arrays.xml 건물 x, y 와 같은 m 단위
//   N x y [호관]          길 교차점 (호관 번호가 있으면 그 건물 자리)
//   E i j [x,y ...]       i번 노드 - j번 노드를 잇는 길 (가운데 꺾이는 점)
//   B x,y x,y ...         건물 외곽선
public class CampusMap {
    public ArrayList<float[]> outlines = new ArrayList<>();   // 건물 외곽선 {x0,y0,x1,y1,...}
    public ArrayList<float[]> paths = new ArrayList<>();      // 길 하나의 점 {x0,y0,...} (from 노드 -> to 노드 방향)
    public ArrayList<int[]> ends = new ArrayList<>();         // 길 하나의 {from 노드, to 노드}
    public ArrayList<Float> lengths = new ArrayList<>();      // 길 하나의 길이 (m)
    public ArrayList<float[]> nodes = new ArrayList<>();      // 노드 {x, y}
    public int[] nodeOf = new int[1000];                      // 호관 번호 -> 노드 번호
    public ArrayList<float[]> roads = new ArrayList<>();      // 보행 그래프에 없는 주변 길 (배경)
    public ArrayList<float[]> greens = new ArrayList<>();     // 운동장·녹지·주차장 모양
    public ArrayList<Character> greenKinds = new ArrayList<>();   // p 운동장, g 녹지, k 주차장
    public int[] bounds;                                      // 보여줄 범위 {minX, minY, maxX, maxY}, 없으면 null

    // "x,y x,y ..." 칸들 -> {x0,y0,x1,y1,...}
    public static float[] points(String[] p, int from) {
        float[] pts = new float[(p.length - from) * 2];
        for (int k = from; k < p.length; k++) {
            String[] xy = p[k].split(",");
            pts[(k - from) * 2] = Float.parseFloat(xy[0]);
            pts[(k - from) * 2 + 1] = Float.parseFloat(xy[1]);
        }
        return pts;
    }

    public CampusMap(String text) {
        Arrays.fill(nodeOf, -1);
        for (String line : text.split("\\r?\\n")) {
            String[] p = line.trim().split(" ");
            if (p[0].equals("N")) {
                if (p.length > 3) nodeOf[Integer.parseInt(p[3])] = nodes.size();
                nodes.add(new float[]{Float.parseFloat(p[1]), Float.parseFloat(p[2])});
            } else if (p[0].equals("E")) {
                int a = Integer.parseInt(p[1]), b = Integer.parseInt(p[2]);
                float[] pts = new float[(p.length - 1) * 2];   // 양 끝 노드 + 가운데 점
                pts[0] = nodes.get(a)[0];
                pts[1] = nodes.get(a)[1];
                for (int k = 3; k < p.length; k++) {
                    String[] xy = p[k].split(",");
                    pts[(k - 2) * 2] = Float.parseFloat(xy[0]);
                    pts[(k - 2) * 2 + 1] = Float.parseFloat(xy[1]);
                }
                pts[pts.length - 2] = nodes.get(b)[0];
                pts[pts.length - 1] = nodes.get(b)[1];
                float len = 0;
                for (int k = 2; k < pts.length; k += 2) len += (float) Math.hypot(pts[k] - pts[k - 2], pts[k + 1] - pts[k - 1]);
                paths.add(pts);
                ends.add(new int[]{a, b});
                lengths.add(len);
            } else if (p[0].equals("B")) {
                outlines.add(points(p, 1));
            } else if (p[0].equals("R")) {
                roads.add(points(p, 1));
            } else if (p[0].equals("G")) {
                greenKinds.add(p[1].charAt(0));
                greens.add(points(p, 2));
            } else if (p[0].equals("X")) {
                bounds = new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), Integer.parseInt(p[4])};
            }
        }
    }

    // a호관 -> b호관 실제 길을 따라가는 점 목록 {x0,y0,x1,y1,...}. 길을 못 찾으면 null
    // 다익스트라 최단 경로
    public float[] route(int a, int b) {
        int from = a >= 0 && a < nodeOf.length ? nodeOf[a] : -1;
        int to = b >= 0 && b < nodeOf.length ? nodeOf[b] : -1;
        if (from < 0 || to < 0) return null;
        int n = nodes.size();
        float[] dist = new float[n];
        int[] prevEdge = new int[n];
        boolean[] done = new boolean[n];
        Arrays.fill(dist, Float.MAX_VALUE);
        Arrays.fill(prevEdge, -1);
        dist[from] = 0;
        for (int round = 0; round < n; round++) {
            int u = -1;
            for (int i = 0; i < n; i++) if (!done[i] && (u < 0 || dist[i] < dist[u])) u = i;
            if (u < 0 || dist[u] == Float.MAX_VALUE || u == to) break;
            done[u] = true;
            for (int e = 0; e < ends.size(); e++) {
                int[] ab = ends.get(e);
                int v = ab[0] == u ? ab[1] : ab[1] == u ? ab[0] : -1;
                if (v < 0 || dist[u] + lengths.get(e) >= dist[v]) continue;
                dist[v] = dist[u] + lengths.get(e);
                prevEdge[v] = e;
            }
        }
        if (dist[to] == Float.MAX_VALUE) return null;

        // 도착점에서 거꾸로 길을 따라가며 점 모으기
        ArrayList<Float> pts = new ArrayList<>();
        int v = to;
        pts.add(nodes.get(v)[1]);
        pts.add(nodes.get(v)[0]);
        while (v != from) {
            int e = prevEdge[v];
            float[] p = paths.get(e);
            boolean forward = ends.get(e)[1] == v;   // 이 길을 from -> to 방향으로 왔는지
            for (int k = 1; k < p.length / 2; k++) {
                int idx = forward ? p.length / 2 - 1 - k : k;
                pts.add(p[idx * 2 + 1]);
                pts.add(p[idx * 2]);
            }
            v = forward ? ends.get(e)[0] : ends.get(e)[1];
        }
        // 거꾸로 모았으니 뒤집기 (y, x 순서로 넣었으므로 뒤집으면 x, y)
        float[] out = new float[pts.size()];
        for (int i = 0; i < out.length; i++) out[i] = pts.get(pts.size() - 1 - i);
        return out;
    }
}
