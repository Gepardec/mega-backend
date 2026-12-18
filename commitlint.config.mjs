const ISSUE_PATTERN = /^\[Gepardec\/mega#(\d+)\]\s(.+)$/;

export default {
  extends: ['@commitlint/config-conventional'],
  parserPreset: {
    parserOpts: {
      headerPattern: /^\[Gepardec\/mega#\d+\]\s(\w+)(?:\(([^)]+)\))?!?: (.+)$/,
      headerCorrespondence: ['type', 'scope', 'subject'],
    },
  },
  plugins: [
    {
      rules: {
        'issue-prefix': (parsed) => {
          const header = parsed.header || '';
          return [
            ISSUE_PATTERN.test(header),
            'header must start with "[Gepardec/mega#<number>] " followed by a conventional commit',
          ];
        },
      },
    },
  ],
  rules: {
    'issue-prefix': [2, 'always'],
    'header-max-length': [2, 'always', 120],
  },
};
